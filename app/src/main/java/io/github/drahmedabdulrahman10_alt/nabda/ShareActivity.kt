package io.github.drahmedabdulrahman10_alt.nabda

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.priorityColor
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.NabdaTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import kotlinx.coroutines.launch
import java.util.Date

/**
 * "مشاركة إلى نَبضة": text or a link shared from any app becomes a task for today. A small sheet
 * floats over the sharing app so the title can be checked first; nothing is saved without «أضف».
 */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shared = sharedTitle(intent)
        if (shared.isBlank()) {
            finish()
            return
        }
        val prefs = getSharedPreferences("nabda_prefs", Context.MODE_PRIVATE)
        val themeMode = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
        val colorTheme = prefs.getString("color_theme", "NABDA") ?: "NABDA"
        setContent {
            val dark = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }
            NabdaTheme(darkTheme = dark, appTheme = AppTheme.fromId(colorTheme)) {
                var title by rememberSaveable { mutableStateOf(shared) }
                var priority by rememberSaveable { mutableStateOf(TaskPriority.MEDIUM) }
                var saving by rememberSaveable { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("مهمة جديدة لليوم") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it.take(MAX_TITLE) },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (option in TaskPriority.entries) {
                                    FilterChip(
                                        selected = priority == option,
                                        onClick = { priority = option },
                                        label = { Text(option.labelAr) },
                                        leadingIcon = {
                                            Box(Modifier.size(8.dp).background(priorityColor(option), CircleShape))
                                        }
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = title.isNotBlank() && !saving,
                            onClick = {
                                saving = true
                                save(title.trim(), priority)
                            }
                        ) { Text("أضف") }
                    },
                    dismissButton = {
                        TextButton(onClick = { finish() }) {
                            Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
            }
        }
    }

    private fun save(title: String, priority: TaskPriority) {
        val app = applicationContext
        lifecycleScope.launch {
            val repository = RepositoryModule.provideNabdaRepository(app)
            val dayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
            val ok = repository.createTask(dayId, title, priority).isSuccess
            Toast.makeText(app, if (ok) "اتضافت لمهام النهارده" else "تعذّر إضافة المهمة", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        private const val MAX_TITLE = 300

        /** The page title and the link from a browser, or just the text from a chat. */
        internal fun sharedTitle(intent: Intent?): String {
            if (intent?.action != Intent.ACTION_SEND) return ""
            val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty().trim()
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
            return combine(subject, text)
        }

        internal fun combine(subject: String, text: String): String {
            val parts = listOf(subject, text).filter { it.isNotBlank() }.distinct()
            // Some apps repeat the subject at the start of the text; keep it once.
            val joined = if (parts.size == 2 && text.startsWith(subject)) text else parts.joinToString(" — ")
            return joined.replace(Regex("\\s*\\n+\\s*"), " ").take(MAX_TITLE)
        }
    }
}
