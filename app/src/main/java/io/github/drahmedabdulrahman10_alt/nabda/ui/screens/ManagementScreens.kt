package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.MusicNote
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaChannels
import android.content.Intent
import android.media.RingtoneManager
import androidx.compose.material.icons.filled.Remove
import io.github.drahmedabdulrahman10_alt.nabda.data.model.daysLabel
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Quote
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.TimeButton
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchPhoneDialer
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchWhatsAppChat
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AmiriFontFamily
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.SettingsViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme

/**
 * 4. Fixed Tasks Management (`FixedTasksScreen`)
 */
@Composable
fun FixedTasksScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    onBackToToday: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val notifier = LocalNotifier.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<FixedTask?>(null) }

    val habits = (uiState as? UiState.Success)?.data?.allFixedTasks ?: emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_fixed_task_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة مهمة يومية") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("fixed_tasks_management_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // The screen title is already in the top bar; keep only a one-line hint here.
                Text(
                    text = "حدّد ما تكرره كل يوم ووقت التذكير.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(habits, key = { it.id }) { habit ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_habit_card_${habit.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = repeatLabel(habit),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (habit.reminderEnabled) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تذكير يومي الساعة ${String.format("%02d:%02d", habit.reminderHour, habit.reminderMinute)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = habit.isActive,
                            onCheckedChange = { active ->
                                viewModel.updateFixedTask(habit.copy(isActive = active))
                            }
                        )
                        IconButton(onClick = { editingHabit = habit }) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل المهمة")
                        }
                        IconButton(onClick = {
                            viewModel.deleteFixedTask(habit.id)
                            notifier.show("تم حذف «${habit.title}»") { viewModel.restoreFixedTask(habit) }
                        }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "حذف المهمة",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingHabit != null) {
        val target = editingHabit
        var title by remember(target) { mutableStateOf(target?.title.orEmpty()) }
        var thresholdStr by remember(target) { mutableStateOf((target?.missedDaysThreshold ?: 5).toString()) }
        var reminderEnabled by remember(target) { mutableStateOf(target?.reminderEnabled ?: true) }
        var hourStr by remember(target) { mutableStateOf((target?.reminderHour ?: 7).toString()) }
        var minuteStr by remember(target) { mutableStateOf((target?.reminderMinute ?: 0).toString()) }
        var weekDays by remember(target) { mutableStateOf(target?.weekDays ?: FixedTask.EVERY_DAY) }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingHabit = null
            },
            title = { Text(if (target == null) "إضافة مهمة يومية" else "تعديل المهمة اليومية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم المهمة اليومية") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_title_input"),
                        singleLine = true
                    )
                    // Repeat days, Saturday first; at least one day stays selected.
                    Text("أيام التكرار", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WEEK_DAY_LETTERS.forEachIndexed { index, letter ->
                            val bit = 1 shl index
                            val selected = weekDays and bit != 0
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = weekDays xor bit
                                        if (next != 0) weekDays = next
                                    }
                                    .testTag("habit_day_$index")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        letter,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تفعيل التذكير اليومي")
                        Checkbox(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }
                    if (reminderEnabled) {
                        TimeButton(
                            "وقت التذكير",
                            (hourStr.toIntOrNull() ?: 7).coerceIn(0, 23),
                            (minuteStr.toIntOrNull() ?: 0).coerceIn(0, 59),
                            Modifier.fillMaxWidth()
                        ) { h, m ->
                            hourStr = h.toString()
                            minuteStr = m.toString()
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val threshold = (thresholdStr.toIntOrNull() ?: 5).coerceIn(1, 365)
                        val hour = (hourStr.toIntOrNull() ?: 7).coerceIn(0, 23)
                        val minute = (minuteStr.toIntOrNull() ?: 0).coerceIn(0, 59)
                        if (target == null) {
                            viewModel.addFixedTask(
                                title = title,
                                missedDaysThreshold = threshold,
                                reminderEnabled = reminderEnabled,
                                reminderHour = hour,
                                reminderMinute = minute,
                                nextOrder = habits.size + 1,
                                weekDays = weekDays
                            )
                        } else {
                            viewModel.updateFixedTask(
                                target.copy(
                                    title = title.trim(),
                                    missedDaysThreshold = threshold,
                                    reminderEnabled = reminderEnabled,
                                    reminderHour = hour,
                                    reminderMinute = minute,
                                    weekDays = weekDays
                                )
                            )
                        }
                        showAddDialog = false
                        editingHabit = null
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_habit_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        editingHabit = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

/** A small preview of a theme (its page, card and accent colours) with its name. */
@Composable
private fun ThemeOption(
    theme: AppTheme,
    night: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = if (night) theme.dark else theme.light
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("theme_option_${theme.name}")
            .padding(vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.background)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(9.dp))
                .padding(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.surface)
                    .align(Alignment.TopStart)
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .align(Alignment.BottomEnd)
            )
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.secondaryContainer)
                    .align(Alignment.BottomStart)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = theme.titleAr,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private val WEEK_DAY_LETTERS = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")
private val WEEK_DAY_NAMES = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

private fun repeatLabel(habit: FixedTask): String =
    if (habit.isEveryDay) {
        "كل يوم"
    } else {
        WEEK_DAY_NAMES.filterIndexed { index, _ -> habit.weekDays and (1 shl index) != 0 }.joinToString("، ")
    }

/**
 * 5. Kinship & Contacts Management (`ContactsScreen`)
 */
@Composable
fun ContactsScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    onBackToToday: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val notifier = LocalNotifier.current
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<Contact?>(null) }

    val contacts = (uiState as? UiState.Success)?.data?.allContacts ?: emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_contact_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة قريب") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("contacts_management_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "سجل صلة الرحم والأقارب ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "الأقارب المثبّتون (كالوالدين) يظهرون يومياً في قائمة المتابعة، بينما يتم التناوب تلقائياً على بقية الأقارب كل يوم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            items(contacts, key = { it.id }) { contact ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_contact_card_${contact.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (contact.isPinned) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "تثبيت يومي",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "مثبّت يومياً",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                Text(
                                    text = contact.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(onClick = { launchPhoneDialer(context, contact.phone) }) {
                                Icon(
                                    Icons.Default.Call,
                                    contentDescription = "اتصال",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { launchWhatsAppChat(context, contact.phone, contact.name) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "واتساب",
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            IconButton(onClick = { editingContact = contact }) {
                                Icon(Icons.Default.Edit, contentDescription = "تعديل")
                            }
                            IconButton(onClick = {
                                viewModel.deleteContact(contact.id)
                                notifier.show("تم حذف «${contact.name}»") { viewModel.restoreContact(contact) }
                            }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingContact != null) {
        val target = editingContact
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var phone by remember(target) { mutableStateOf(target?.phone.orEmpty()) }
        var isPinned by remember(target) { mutableStateOf(target?.isPinned ?: false) }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingContact = null
            },
            title = { Text(if (target == null) "إضافة قريب (صلة رحم)" else "تعديل بيانات القريب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("صلة القرابة أو الاسم (مثال: الوالدة، العم أحمد)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_name_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف (مع رمز الدولة لواتساب)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_phone_input"),
                        singleLine = true
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تثبيت يومي (يظهر كل يوم كالوالدين)")
                        Checkbox(
                            checked = isPinned,
                            onCheckedChange = { isPinned = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == null) {
                            viewModel.addContact(name, phone, isPinned)
                        } else {
                            viewModel.updateContact(
                                target.copy(
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    isPinned = isPinned
                                )
                            )
                        }
                        showAddDialog = false
                        editingContact = null
                    },
                    enabled = name.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier.testTag("save_contact_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        editingContact = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

/**
 * 6. Quotes Library (`QuotesScreen`)
 */
@Composable
fun QuotesScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    onBackToToday: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val notifier = LocalNotifier.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingQuote by remember { mutableStateOf<Quote?>(null) }

    val quotes = (uiState as? UiState.Success)?.data?.allQuotes ?: emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_quote_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة حكمة أو آية") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("quotes_library_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "مكتبة الحِكم والاقتباسات الإيمانية ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "تظهر هذه الآيات والحِكم بالتناوب في بطاقة إشراقة اليوم وفي الإشعارات الصباحية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            items(quotes, key = { it.id }) { quote ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_item_card_${quote.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = quote.text,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = AmiriFontFamily
                                    )
                                )
                                if (!quote.author.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "— ${quote.author}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            if (!quote.id.startsWith("default_")) {
                                IconButton(onClick = { editingQuote = quote }) {
                                    Icon(Icons.Default.Edit, contentDescription = "تعديل الاقتباس")
                                }
                                IconButton(onClick = {
                                    viewModel.deleteQuote(quote.id)
                                    notifier.show("تم حذف الاقتباس") { viewModel.restoreQuote(quote) }
                                }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "حذف الاقتباس",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingQuote != null) {
        val target = editingQuote
        var text by remember(target) { mutableStateOf(target?.text.orEmpty()) }
        var author by remember(target) { mutableStateOf(target?.author.orEmpty()) }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingQuote = null
            },
            title = { Text(if (target == null) "إضافة آية أو حكمة جديدة" else "تعديل الاقتباس") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص الآية أو الحكمة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .testTag("quote_text_input"),
                        maxLines = 4
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("المصدر أو القائل (اختياري)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quote_author_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == null) {
                            viewModel.addQuote(text, author.takeIf { it.isNotBlank() })
                        } else {
                            viewModel.updateQuote(target.id, text, author.takeIf { it.isNotBlank() })
                        }
                        showAddDialog = false
                        editingQuote = null
                    },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.testTag("save_quote_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        editingQuote = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

/**
 * 7. User Settings, AI Provider Configuration & Smart Notification Engine (`SettingsScreen`)
 */
@Composable
fun SettingsScreen(
    settingsState: UiState<UserSettings>,
    saveMessage: String?,
    onClearMessage: () -> Unit,
    viewModel: SettingsViewModel,
    onBackToToday: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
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
                Text(settingsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val current = settingsState.data
            var draft by remember { mutableStateOf(current) }
            // Every change is saved on its own, shortly after the last edit, and once more on leaving.
            LaunchedEffect(draft) {
                if (draft != current) {
                    delay(400)
                    viewModel.updateSettings(context, draft)
                }
            }
            val latestDraft by rememberUpdatedState(draft)
            val latestSaved by rememberUpdatedState(current)
            DisposableEffect(Unit) {
                onDispose { if (latestDraft != latestSaved) viewModel.updateSettings(context, latestDraft) }
            }
            var showApiKey by remember { mutableStateOf(false) }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("settings_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!saveMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_status_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = saveMessage,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearMessage) {
                                    Text("حسناً")
                                }
                            }
                        }
                    }
                }

                // Android 13+ Runtime Notification Permission Card
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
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
                                        text = "اسمح لتطبيق نَبضة بإرسال إشراقة الصباح وتذكيرات صلة الرحم والعادات.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    modifier = Modifier.testTag("grant_notifications_permission_button")
                                ) {
                                    Text("السماح")
                                }
                            }
                        }
                    }
                }

                // 1. Appearance Card ("المظهر والعرض")
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "المظهر والعرض",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            // Day / night: follow the phone, or pin one.
                            val modes = listOf("SYSTEM" to "تلقائي", "LIGHT" to "نهار", "DARK" to "ليل")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                modes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = draft.themeMode == mode,
                                        onClick = {
                                            draft = draft.copy(themeMode = mode)
                                            viewModel.updateSettings(context, draft)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                        modifier = Modifier.testTag("theme_mode_$mode")
                                    ) { Text(label) }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "الثيم",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val night = when (draft.themeMode) {
                                "DARK" -> true
                                "LIGHT" -> false
                                else -> isSystemInDarkTheme()
                            }
                            AppTheme.entries.chunked(3).forEach { rowThemes ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    rowThemes.forEach { theme ->
                                        ThemeOption(
                                            theme = theme,
                                            night = night,
                                            selected = AppTheme.fromId(draft.colorTheme) == theme,
                                            onClick = {
                                                draft = draft.copy(colorTheme = theme.name)
                                                viewModel.updateSettings(context, draft)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. AI Assistant Configuration Card ("المساعد الذكي")
                item {
                    val isOpenRouter = draft.normalizedProvider() == AiTaskAssistantService.PROVIDER_OPENROUTER
                    val activeApiKey = if (isOpenRouter) draft.openRouterApiKey else draft.geminiApiKey

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_settings_card"),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "المساعد الذكي",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "اختر مزود الخدمة وأدخل مفتاح الخدمة لإضافة المهام بالصوت أو النص الذكي وترتيب أولوياتها تلقائياً",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Provider Selector (FilterChip Row)
                            Text(
                                text = "مزوّد خدمة الذكاء الاصطناعي:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilterChip(
                                    selected = !isOpenRouter,
                                    onClick = {
                                        val updatedModel = if (
                                            draft.aiModelName.isBlank() ||
                                            draft.aiModelName == AiTaskAssistantService.DEFAULT_OPENROUTER_MODEL ||
                                            draft.aiModelName == "openai/gpt-4o-mini"
                                        ) {
                                            AiTaskAssistantService.DEFAULT_GEMINI_MODEL
                                        } else {
                                            draft.aiModelName
                                        }
                                        draft = draft.copy(
                                            aiProvider = AiTaskAssistantService.PROVIDER_GEMINI,
                                            aiModelName = updatedModel
                                        )
                                    },
                                    label = { Text("Gemini") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("provider_chip_gemini")
                                )

                                FilterChip(
                                    selected = isOpenRouter,
                                    onClick = {
                                        val updatedModel = if (
                                            draft.aiModelName.isBlank() ||
                                            draft.aiModelName == AiTaskAssistantService.DEFAULT_GEMINI_MODEL
                                        ) {
                                            AiTaskAssistantService.DEFAULT_OPENROUTER_MODEL
                                        } else {
                                            draft.aiModelName
                                        }
                                        draft = draft.copy(
                                            aiProvider = AiTaskAssistantService.PROVIDER_OPENROUTER,
                                            aiModelName = updatedModel
                                        )
                                    },
                                    label = { Text("OpenRouter") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("provider_chip_openrouter")
                                )
                            }

                            // API Key Input with Visibility Toggle and Paste Button
                            OutlinedTextField(
                                value = activeApiKey,
                                onValueChange = { newValue ->
                                    draft = if (isOpenRouter) {
                                        draft.copy(openRouterApiKey = newValue)
                                    } else {
                                        draft.copy(geminiApiKey = newValue)
                                    }
                                },
                                label = {
                                    Text(
                                        if (isOpenRouter) {
                                            "مفتاح OpenRouter"
                                        } else {
                                            "مفتاح Gemini"
                                        }
                                    )
                                },
                                placeholder = {
                                    Text(if (isOpenRouter) "sk-or-v1-..." else "AIzaSy...")
                                },
                                visualTransformation = if (showApiKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { showApiKey = !showApiKey },
                                            modifier = Modifier.testTag("toggle_api_key_visibility_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (showApiKey) {
                                                    Icons.Default.VisibilityOff
                                                } else {
                                                    Icons.Default.Visibility
                                                },
                                                contentDescription = "إظهار أو إخفاء المفتاح"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                                if (clipText.isNotEmpty()) {
                                                    draft = if (isOpenRouter) {
                                                        draft.copy(openRouterApiKey = clipText)
                                                    } else {
                                                        draft.copy(geminiApiKey = clipText)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("paste_api_key_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentPaste,
                                                contentDescription = "لصق المفتاح"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_api_key_input"),
                                singleLine = true
                            )

                            // Model Name Input
                            OutlinedTextField(
                                value = draft.aiModelName,
                                onValueChange = { draft = draft.copy(aiModelName = it) },
                                label = { Text("اسم النموذج") },
                                supportingText = {
                                    Text(
                                        if (isOpenRouter) {
                                            "الافتراضي لـ OpenRouter: google/gemini-2.5-flash أو openai/gpt-4o-mini"
                                        } else {
                                            "الافتراضي لـ Gemini: gemini-2.5-flash"
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_model_name_input"),
                                singleLine = true
                            )

                            // Test Connection Button
                            FilledTonalButton(
                                onClick = { viewModel.testAiConnection(draft) },
                                enabled = !isTestingAi,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_ai_connection_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isTestingAi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جارٍ اختبار الاتصال...")
                                } else {
                                    Icon(Icons.Default.Bolt, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اختبار الاتصال بالذكاء الاصطناعي")
                                }
                            }
                        }
                    }
                }

                // 3. Daily Quote Notifications Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "إشعارات إشراقة وحكمة اليوم الصباحية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (!draft.quoteNotificationsEnabled) "متوقفة" else if (draft.useRandomTimeForQuotes) "في وقت عشوائي بين ${formatClock(draft.quoteRandomStartHour, 0)} و${formatClock(draft.quoteRandomEndHour, 0)}" else "كل يوم ${formatClock(draft.quoteNotificationHour, draft.quoteNotificationMinute)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = draft.quoteNotificationsEnabled,
                                    onCheckedChange = { draft = draft.copy(quoteNotificationsEnabled = it) }
                                )
                            }

                            if (draft.quoteNotificationsEnabled) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("استخدام نافذة وقت عشوائية في الصباح")
                                    Switch(
                                        checked = draft.useRandomTimeForQuotes,
                                        onCheckedChange = { draft = draft.copy(useRandomTimeForQuotes = it) }
                                    )
                                }

                                if (draft.useRandomTimeForQuotes) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeButton("من", draft.quoteRandomStartHour, 0, Modifier.weight(1f)) { h, _ ->
                                            draft = draft.copy(quoteRandomStartHour = h)
                                        }
                                        TimeButton("إلى", draft.quoteRandomEndHour, 0, Modifier.weight(1f)) { h, _ ->
                                            draft = draft.copy(quoteRandomEndHour = h)
                                        }
                                    }
                                } else {
                                    TimeButton("الوقت", draft.quoteNotificationHour, draft.quoteNotificationMinute, Modifier.fillMaxWidth()) { h, m ->
                                        draft = draft.copy(quoteNotificationHour = h, quoteNotificationMinute = m)
                                    }
                                }

                                LoudSwitch(draft.loudQuotes) { draft = draft.copy(loudQuotes = it) }
                                FilledTonalButton(
                                    onClick = { viewModel.sendTestNotification(context, "quote") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تجربة إشعار حكمة اليوم الآن")
                                }
                            }
                        }
                    }
                }

                // 4. Kinship Notifications Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "إشعارات تذكير صلة الرحم المسائية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (!draft.contactNotificationsEnabled) "متوقفة" else if (draft.useRandomTimeForContacts) "في وقت عشوائي بين ${formatClock(draft.contactRandomStartHour, 0)} و${formatClock(draft.contactRandomEndHour, 0)}" else "كل يوم ${formatClock(draft.contactNotificationHour, draft.contactNotificationMinute)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = draft.contactNotificationsEnabled,
                                    onCheckedChange = { draft = draft.copy(contactNotificationsEnabled = it) }
                                )
                            }

                            if (draft.contactNotificationsEnabled) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("استخدام نافذة وقت عشوائية في المساء")
                                    Switch(
                                        checked = draft.useRandomTimeForContacts,
                                        onCheckedChange = { draft = draft.copy(useRandomTimeForContacts = it) }
                                    )
                                }

                                if (draft.useRandomTimeForContacts) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeButton("من", draft.contactRandomStartHour, 0, Modifier.weight(1f)) { h, _ ->
                                            draft = draft.copy(contactRandomStartHour = h)
                                        }
                                        TimeButton("إلى", draft.contactRandomEndHour, 0, Modifier.weight(1f)) { h, _ ->
                                            draft = draft.copy(contactRandomEndHour = h)
                                        }
                                    }
                                } else {
                                    TimeButton("الوقت", draft.contactNotificationHour, draft.contactNotificationMinute, Modifier.fillMaxWidth()) { h, m ->
                                        draft = draft.copy(contactNotificationHour = h, contactNotificationMinute = m)
                                    }
                                }

                                LoudSwitch(draft.loudContacts) { draft = draft.copy(loudContacts = it) }
                                FilledTonalButton(
                                    onClick = { viewModel.sendTestNotification(context, "contact") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تجربة إشعار صلة الرحم الآن")
                                }
                            }
                        }
                    }
                }

                // Notification sounds: Nabda's tones, the user's picks, or the phone's sound for all.
                item {
                    NotificationSoundsCard(draft = draft, onChange = { draft = it })
                }

                // 5. Missed Habit Alerts Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تنبيهات الانقطاع عن المهام اليومية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (!draft.habitAlertsEnabled) "متوقفة" else "تذكير ${formatClock(draft.habitAlertHour, draft.habitAlertMinute)} إذا انقطعت ${daysLabel(draft.habitMissedDays)} عن مهمة يومية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = draft.habitAlertsEnabled,
                                    onCheckedChange = { draft = draft.copy(habitAlertsEnabled = it) }
                                )
                            }
                            if (draft.habitAlertsEnabled) {
                                HorizontalDivider()
                                TimeButton("وقت التنبيه", draft.habitAlertHour, draft.habitAlertMinute, Modifier.fillMaxWidth()) { h, m ->
                                    draft = draft.copy(habitAlertHour = h, habitAlertMinute = m)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("ذكّرني إذا انقطعت", modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { draft = draft.copy(habitMissedDays = (draft.habitMissedDays - 1).coerceAtLeast(1)) },
                                        enabled = draft.habitMissedDays > 1
                                    ) { Icon(Icons.Default.Remove, contentDescription = "أقل") }
                                    Text(
                                        text = daysLabel(draft.habitMissedDays),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { draft = draft.copy(habitMissedDays = (draft.habitMissedDays + 1).coerceAtMost(30)) },
                                        enabled = draft.habitMissedDays < 30
                                    ) { Icon(Icons.Default.Add, contentDescription = "أكثر") }
                                }
                                LoudSwitch(draft.loudHabits) { draft = draft.copy(loudHabits = it) }
                                FilledTonalButton(
                                    onClick = { viewModel.sendTestNotification(context, "habit") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تجربة تنبيه المهام اليومية الآن")
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}

/** A switch that makes one kind of notification ring on the alarm volume. */
@Composable
private fun LoudSwitch(
    checked: Boolean,
    label: String = "يرن كالمنبّه حتى لو صوت الإشعارات منخفض",
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Chooses the sound of each kind of notification, and whether focus and task reminders ring loudly. */
@Composable
private fun NotificationSoundsCard(draft: UserSettings, onChange: (UserSettings) -> Unit) {
    val context = LocalContext.current
    val systemMode = draft.soundMode == "SYSTEM"
    var picking by remember { mutableStateOf<NabdaChannels.Kind?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val kind = picking ?: return@rememberLauncherForActivityResult
        picking = null
        if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            ?: return@rememberLauncherForActivityResult
        onChange(draft.copy(customSounds = draft.customSounds + (kind.name to uri.toString())))
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("أصوات الإشعارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("NABDA" to "أصوات نَبضة", "SYSTEM" to "صوت الهاتف للكل").forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = draft.soundMode == mode,
                        onClick = { onChange(draft.copy(soundMode = mode)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                    ) { Text(label) }
                }
            }
            if (systemMode) {
                Text(
                    "كل الإشعارات بصوت إشعارات الهاتف.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "اضغط على أي نوع لتختار له نغمة من نغمات الهاتف.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NabdaChannels.choosable.forEach { kind ->
                    val picked = draft.customSounds[kind.name]?.takeIf { it.isNotBlank() }
                    val soundName = remember(picked) {
                        picked?.let {
                            runCatching {
                                RingtoneManager.getRingtone(context, android.net.Uri.parse(it))?.getTitle(context)
                            }.getOrNull()
                        } ?: "نغمة نَبضة"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                picking = kind
                                picker.launch(
                                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, kind.nameAr)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                        .putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                            picked?.let(android.net.Uri::parse)
                                        )
                                )
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.nameAr, style = MaterialTheme.typography.bodyMedium)
                            Text(soundName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (picked != null) {
                            TextButton(onClick = { onChange(draft.copy(customSounds = draft.customSounds - kind.name)) }) {
                                Text("نغمة نَبضة")
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Text(
                "«يرن كالمنبّه» يُسمَع حتى لو كان صوت الإشعارات في الهاتف منخفضًا، لكن ليس في الوضع الصامت أو «عدم الإزعاج».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LoudSwitch(draft.loudFocus, label = "انتهاء جلسة التركيز والراحة يرن كالمنبّه") { onChange(draft.copy(loudFocus = it)) }
            LoudSwitch(draft.loudTasks, label = "تذكير المهام ومواعيد المهام اليومية يرن كالمنبّه") { onChange(draft.copy(loudTasks = it)) }
        }
    }
}
