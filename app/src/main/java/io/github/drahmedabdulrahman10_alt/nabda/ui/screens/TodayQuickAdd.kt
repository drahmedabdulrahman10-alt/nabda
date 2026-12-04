package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Mic
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.speech.RecognizerIntent
import android.content.ActivityNotFoundException
import android.content.Intent
import io.github.drahmedabdulrahman10_alt.nabda.util.formatCountdown
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import androidx.compose.material.icons.filled.Timer
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ReminderChoiceDialog
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.ParsedQuickAdd
import io.github.drahmedabdulrahman10_alt.nabda.util.QuickAddParser
import io.github.drahmedabdulrahman10_alt.nabda.util.fallbackMinuteAfterPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.hasPrayerLocation
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.delay

@Composable
internal fun QuickAddBar(
    focusRequest: Int,
    onAdd: (String, TaskPriority, Int?, String?, String?) -> Unit,
    onOpenAi: () -> Unit,
    settings: UserSettings = UserSettings(),
    selectedDayId: String = ""
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    var text by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf(TaskPriority.MEDIUM) }
    var prioritySetByUser by rememberSaveable { mutableStateOf(false) }
    var reminder by rememberSaveable { mutableStateOf<Int?>(null) }
    var reminderPrayer by rememberSaveable { mutableStateOf<String?>(null) }
    var useSmartParse by rememberSaveable { mutableStateOf(true) }
    var showReminderChooser by remember { mutableStateOf(false) }
    val parsed = remember(text) { QuickAddParser.parse(text, LocalDate.now()) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            delay(150)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    // Dictation through Android's own speech screen: no permission and no AI key needed.
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!heard.isNullOrBlank()) text = (if (text.isBlank()) heard else "$text $heard").take(300)
    }
    // Notifications are asked for when first needed: the first reminder.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) notifier.show("الإشعارات مقفولة، فلن يرن التذكير. فعّلها من إعدادات الهاتف.")
    }
    val requestNotificationPermissionIfNeeded = {
        if (!NabdaNotificationEngine.hasNotificationPermission(context) && android.os.Build.VERSION.SDK_INT >= 33) {
            askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val submit = {
        if (text.isNotBlank()) {
            val applyParsed = useSmartParse && parsed.understood
            val effectiveTitle = if (applyParsed) parsed.title else text
            val effectivePriority = if (applyParsed && !prioritySetByUser && parsed.highPriority) {
                TaskPriority.HIGH
            } else {
                priority
            }
            val manualReminder = reminder != null || reminderPrayer != null
            val effectiveReminder = if (manualReminder) {
                reminder
            } else if (applyParsed) {
                parsed.reminderMinute
            } else {
                null
            }
            val effectiveReminderPrayer = if (manualReminder) {
                reminderPrayer
            } else if (applyParsed) {
                parsed.reminderPrayer?.name
            } else {
                null
            }
            val parsedDayOffset = if (applyParsed) parsed.dayOffset else null
            val targetDate = parsedDayOffset?.let { ArabicCalendarUtils.addDays(Date(), it) }
            val targetDayId = targetDate?.let { ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, it) }

            if (!manualReminder && (effectiveReminder != null || effectiveReminderPrayer != null)) {
                requestNotificationPermissionIfNeeded()
            }

            onAdd(effectiveTitle, effectivePriority, effectiveReminder, effectiveReminderPrayer, targetDayId)

            if (parsedDayOffset != null && targetDate != null && targetDayId != null && targetDayId != selectedDayId) {
                notifier.show(addedToDayMessage(parsedDayOffset, targetDate))
            }

            text = ""
            priority = TaskPriority.MEDIUM
            prioritySetByUser = false
            reminder = null
            reminderPrayer = null
            useSmartParse = true
        }
    }
    val pickClockTime = {
        val start = reminder ?: (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23) * 60
        android.app.TimePickerDialog(
            context,
            { _, hour, minute ->
                reminder = hour * 60 + minute
                reminderPrayer = null
                requestNotificationPermissionIfNeeded()
            },
            start / 60,
            start % 60,
            android.text.format.DateFormat.is24HourFormat(context)
        ).show()
    }
    if (showReminderChooser) {
        ReminderChoiceDialog(
            onPickClock = {
                showReminderChooser = false
                pickClockTime()
            },
            onPickPrayer = { prayer ->
                showReminderChooser = false
                val taskDate = ArabicCalendarUtils.dateFromDayId(selectedDayId)
                    ?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
                    ?: LocalDate.now()
                reminderPrayer = prayer.name
                reminder = fallbackMinuteAfterPrayer(prayer, settings, taskDate)
                requestNotificationPermissionIfNeeded()
            },
            onDismiss = { showReminderChooser = false },
            hasLocation = settings.hasPrayerLocation()
        )
    }
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
            // While typing: the reminder and the priority, so the task is added complete in one go.
            if (text.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 4.dp)
                ) {
                    if (parsed.understood) {
                        FilterChip(
                            selected = useSmartParse,
                            onClick = { useSmartParse = !useSmartParse },
                            label = {
                                Text(
                                    text = formatParsedChipLabel(parsed),
                                    textDecoration = if (useSmartParse) TextDecoration.None else TextDecoration.LineThrough
                                )
                            }
                        )
                    }
                    val hasReminder = reminder != null || reminderPrayerLabel(reminderPrayer) != null
                    val reminderChipText = reminderPrayerLabel(reminderPrayer)?.let { "تذكير $it ✕" }
                        ?: reminder?.let { "تذكير ${formatClock(it)} ✕" }
                        ?: "تذكير"
                    FilterChip(
                        selected = hasReminder,
                        onClick = {
                            if (hasReminder) {
                                reminder = null
                                reminderPrayer = null
                            } else {
                                showReminderChooser = true
                            }
                        },
                        label = { Text(reminderChipText) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    )
                    for (option in listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW)) {
                        FilterChip(
                            selected = priority == option,
                            onClick = {
                                priority = option
                                prioritySetByUser = true
                            },
                            label = { Text(option.labelAr) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(priorityColor(option), CircleShape)
                                )
                            }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = text,
                    onValueChange = {
                        val next = it.take(300)
                        if (next.isBlank()) useSmartParse = true
                        text = next
                    },
                    placeholder = { Text("أضف مهمة…") },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    // Keep the keyboard open after adding so several tasks can be typed in a row.
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    leadingIcon = if (text.isBlank()) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        priority = priority.next()
                                        prioritySetByUser = true
                                    }
                                    .heightIn(min = 40.dp)
                                    .padding(horizontal = 8.dp)
                                    .semantics { contentDescription = "الأولوية: ${priority.labelAr}" }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(priorityColor(priority), CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(priority.labelAr, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else {
                        null
                    },
                    trailingIcon = {
                        Row {
                            IconButton(onClick = {
                                try {
                                    dictate.launch(
                                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                            .putExtra(RecognizerIntent.EXTRA_PROMPT, "قل المهمة")
                                    )
                                } catch (e: ActivityNotFoundException) {
                                    notifier.show("الإملاء الصوتي غير متاح على هذا الهاتف")
                                }
                            }) {
                                Icon(Icons.Default.Mic, contentDescription = "إملاء المهمة بالصوت")
                            }
                            IconButton(onClick = onOpenAi) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "إضافة عدة مهام من نص")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = submit, enabled = text.isNotBlank(), modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إضافة المهمة")
                }
            }
        }
    }
}

/** Shown on "اليوم" while a focus session runs; tapping it returns to the timer. */
@Composable
internal fun FocusBanner(state: io.github.drahmedabdulrahman10_alt.nabda.focus.FocusState) {
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        now = System.currentTimeMillis()
        // Only a running phase counts down; paused or waiting shows a fixed time, so no ticking.
        while (state.endsAt != 0L) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val remaining = state.remaining(now)
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clickable { FocusTimer.openScreen(null) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(
                text = state.title,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = when {
                    state.phase == io.github.drahmedabdulrahman10_alt.nabda.focus.FocusPhase.READY -> "الراحة انتهت"
                    else -> formatCountdown(remaining) +
                        if (state.isPaused) " • متوقف" else ""
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

private fun formatParsedChipLabel(parsed: ParsedQuickAdd): String {
    val parts = buildList {
        parsed.dayOffset?.let { offset ->
            add(
                when (offset) {
                    0 -> "النهارده"
                    1 -> "بكرة"
                    2 -> "بعد بكرة"
                    else -> ArabicCalendarUtils.formatDayAndMonthArabic(
                        ArabicCalendarUtils.addDays(Date(), offset)
                    )
                }
            )
        }
        when {
            parsed.reminderMinute != null -> add(formatClock(parsed.reminderMinute))
            parsed.reminderPrayer != null -> add(reminderPrayerLabel(parsed.reminderPrayer))
        }
        if (parsed.highPriority) add(TaskPriority.HIGH.labelAr)
    }
    return "فهمت: ${parts.joinToString(" · ")}"
}

private fun addedToDayMessage(dayOffset: Int, targetDate: Date): String = when (dayOffset) {
    0 -> "اتضافت ليوم النهارده"
    1 -> "اتضافت ليوم بكرة"
    2 -> "اتضافت ليوم بعد بكرة"
    else -> "اتضافت ليوم ${ArabicCalendarUtils.formatDayAndMonthArabic(targetDate).substringBefore(' ')}"
}

private fun TaskPriority.next(): TaskPriority = when (this) {
    TaskPriority.MEDIUM -> TaskPriority.HIGH
    TaskPriority.HIGH -> TaskPriority.LOW
    TaskPriority.LOW -> TaskPriority.MEDIUM
}
