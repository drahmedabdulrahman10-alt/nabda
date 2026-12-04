package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupManager
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ErrorRetry
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ShowMessages
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.SettingsViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import kotlinx.coroutines.delay

/**
 * User Settings, Worship, Reminders, Sounds, Appearance, Optional AI Assistant & Backup (`SettingsScreen`).
 */
@Composable
fun SettingsScreen(
    settingsState: UiState<UserSettings>,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    ShowMessages(viewModel.saveMessage, viewModel::clearMessage)
    val isTestingAi by viewModel.isTestingAiConnection.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(NabdaNotificationEngine.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    when (settingsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorRetry(settingsState.message, onRetry = viewModel::retryLoad)
            }
        }
        is UiState.Success -> {
            val current = settingsState.data
            var draft by remember { mutableStateOf(current) }

            // Repository owns the azkar daily-task link fields, so reflect their updates in draft.
            LaunchedEffect(
                current.azkarAsDailyTasks,
                current.morningAzkarTaskId,
                current.eveningAzkarTaskId
            ) {
                if (draft.azkarAsDailyTasks != current.azkarAsDailyTasks ||
                    draft.morningAzkarTaskId != current.morningAzkarTaskId ||
                    draft.eveningAzkarTaskId != current.eveningAzkarTaskId
                ) {
                    draft = draft.copy(
                        azkarAsDailyTasks = current.azkarAsDailyTasks,
                        morningAzkarTaskId = current.morningAzkarTaskId,
                        eveningAzkarTaskId = current.eveningAzkarTaskId
                    )
                }
            }

            // Every change is saved on its own, shortly after the last edit, and once more on leaving.
            LaunchedEffect(draft) {
                if (draft != current) {
                    delay(400)
                    viewModel.updateSettings(draft)
                }
            }
            val latestDraft by rememberUpdatedState(draft)
            val latestSaved by rememberUpdatedState(current)
            DisposableEffect(Unit) {
                onDispose { if (latestDraft != latestSaved) viewModel.updateSettings(latestDraft) }
            }

            var worshipOpen by rememberSaveable { mutableStateOf(false) }
            var remindersOpen by rememberSaveable { mutableStateOf(false) }
            var soundsOpen by rememberSaveable { mutableStateOf(false) }
            var appearanceOpen by rememberSaveable { mutableStateOf(false) }
            var aiOpen by rememberSaveable { mutableStateOf(false) }
            var backupOpen by rememberSaveable { mutableStateOf(false) }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("settings_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        NotificationPermissionCard(
                            onGrantClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        )
                    }
                }

                // 1. Worship ("العبادات")
                item {
                    SettingsAccordionCard(
                        title = "العبادات",
                        summary = worshipSummary(draft),
                        expanded = worshipOpen,
                        onToggle = { worshipOpen = !worshipOpen }
                    ) {
                        WorshipSection(
                            draft = draft,
                            onUpdate = { transform -> draft = transform(draft) },
                            onSetAzkarDailyTasks = viewModel::setAzkarDailyTasks
                        )
                    }
                }

                // 2. Reminders ("التذكيرات")
                item {
                    val anyReminderOn = draft.quoteNotificationsEnabled ||
                        draft.contactNotificationsEnabled ||
                        draft.habitAlertsEnabled ||
                        draft.weeklySummaryEnabled
                    SettingsAccordionCard(
                        title = "التذكيرات",
                        summary = remindersSummary(draft),
                        expanded = remindersOpen,
                        onToggle = { remindersOpen = !remindersOpen },
                        masterChecked = anyReminderOn,
                        onMasterCheckedChange = { enabled ->
                            draft = draft.copy(
                                quoteNotificationsEnabled = enabled,
                                contactNotificationsEnabled = enabled,
                                habitAlertsEnabled = enabled,
                                weeklySummaryEnabled = enabled
                            )
                        }
                    ) {
                        RemindersSection(
                            draft = draft,
                            onChange = { draft = it },
                            onSendTest = { type -> viewModel.sendTestNotification(context, type) }
                        )
                    }
                }

                // 3. Sounds ("الأصوات")
                item {
                    SettingsAccordionCard(
                        title = "الأصوات",
                        summary = soundSummary(draft),
                        expanded = soundsOpen,
                        onToggle = { soundsOpen = !soundsOpen }
                    ) {
                        NotificationSoundsCard(
                            draft = draft,
                            onChange = { draft = it }
                        )
                    }
                }

                // 4. Appearance ("المظهر والعرض")
                item {
                    SettingsAccordionCard(
                        title = "المظهر والعرض",
                        summary = appearanceSummary(draft),
                        expanded = appearanceOpen,
                        onToggle = { appearanceOpen = !appearanceOpen }
                    ) {
                        AppearanceSection(
                            draft = draft,
                            onChange = { draft = it },
                            onImmediateChange = { updated ->
                                draft = updated
                                viewModel.updateSettings(updated)
                            }
                        )
                    }
                }

                // 5. Optional AI Assistant ("المساعد الذكي")
                item {
                    SettingsAccordionCard(
                        title = "المساعد الذكي",
                        summary = aiSummary(draft),
                        expanded = aiOpen,
                        onToggle = { aiOpen = !aiOpen },
                        modifier = Modifier.testTag("ai_settings_card")
                    ) {
                        AiSection(
                            draft = draft,
                            isTestingAi = isTestingAi,
                            onChange = { draft = it },
                            onTestConnection = { viewModel.testAiConnection(draft) }
                        )
                    }
                }

                // 6. Backup ("النسخ الاحتياطي"): per-phone state, kept out of UserSettings.
                item {
                    val backupRevision by BackupManager.revision.collectAsStateWithLifecycle()
                    val lastBackupAt = remember(backupRevision) { BackupManager.lastBackupAt(context) }
                    SettingsAccordionCard(
                        title = "النسخ الاحتياطي",
                        summary = backupSummary(lastBackupAt),
                        expanded = backupOpen,
                        onToggle = { backupOpen = !backupOpen }
                    ) {
                        // The restored settings replace the draft, or leaving the screen would save the old one back.
                        BackupSection(onRestored = { restored -> draft = restored })
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(onGrantClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تفعيل إذن الإشعارات الذكية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "اسمح لتطبيق نَبضة بإرسال حكمة اليوم وتذكيرات المهام وصلة الرحم.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onGrantClick,
                modifier = Modifier.testTag("grant_notifications_permission_button")
            ) {
                Text("السماح")
            }
        }
    }
}

@Composable
private fun SettingsAccordionCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    masterChecked: Boolean? = null,
    onMasterCheckedChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "section_chevron"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (masterChecked != null && onMasterCheckedChange != null) {
                    Switch(
                        checked = masterChecked,
                        onCheckedChange = onMasterCheckedChange
                    )
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "إغلاق" else "فتح",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

private fun worshipSummary(s: UserSettings): String {
    val hasLocation = s.prayerLat != null && s.prayerLon != null
    val parts = buildList {
        if (s.prayerRemindersEnabled && hasLocation) add("الصلاة")
        if (s.morningAzkarEnabled || s.eveningAzkarEnabled) add("الأذكار")
        if (s.salawatEnabled) add("الصلاة على النبي ﷺ")
    }
    return if (parts.isEmpty()) "متوقفة" else parts.joinToString(" · ")
}

private fun remindersSummary(s: UserSettings): String {
    val parts = buildList {
        if (s.quoteNotificationsEnabled) {
            val quoteText = if (s.useRandomTimeForQuotes) {
                "حكمة (عشوائي)"
            } else {
                "حكمة ${formatClock(s.quoteNotificationHour, s.quoteNotificationMinute)}"
            }
            add(quoteText)
        }
        if (s.contactNotificationsEnabled) {
            val contactText = if (s.useRandomTimeForContacts) {
                "صلة الرحم (عشوائي)"
            } else {
                "صلة الرحم ${formatClock(s.contactNotificationHour, s.contactNotificationMinute)}"
            }
            add(contactText)
        }
        if (s.habitAlertsEnabled) {
            add("الانقطاع")
        }
        if (s.weeklySummaryEnabled) {
            add("ملخص الأسبوع")
        }
    }
    return if (parts.isEmpty()) "متوقفة" else parts.joinToString(" · ")
}

private fun soundSummary(s: UserSettings): String =
    if (s.soundMode == "SYSTEM") "صوت الهاتف للكل" else "أصوات نَبضة"

private fun appearanceSummary(s: UserSettings): String {
    val modeLabel = when (s.themeMode) {
        "LIGHT" -> "نهار"
        "DARK" -> "ليل"
        else -> "تلقائي"
    }
    val theme = AppTheme.fromId(s.colorTheme)
    val colorPart = if (theme == AppTheme.DYNAMIC) theme.titleAr else "ألوان ${theme.titleAr}"
    return "$modeLabel · $colorPart"
}

private fun aiSummary(s: UserSettings): String {
    val provider = if (s.normalizedProvider() == AiTaskAssistantService.PROVIDER_OPENROUTER) {
        "OpenRouter"
    } else {
        "Gemini"
    }
    return "اختياري · $provider"
}
