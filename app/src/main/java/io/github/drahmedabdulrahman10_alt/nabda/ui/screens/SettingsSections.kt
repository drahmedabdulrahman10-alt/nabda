package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.notifications.BuiltInSounds
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaChannels
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.readText
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.TimeButton
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.AsrMadhab
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerCities
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerCity
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerMethod
import io.github.drahmedabdulrahman10_alt.nabda.util.calculatePrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.currentCoarseLocation
import io.github.drahmedabdulrahman10_alt.nabda.util.daysLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.hasCoarseLocationPermission
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun WorshipSection(
    draft: UserSettings,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
    onSetAzkarDailyTasks: (Boolean) -> Unit
) {
    val hasLocation = draft.prayerLat != null && draft.prayerLon != null

    PrayerTimesSubSection(
        draft = draft,
        onUpdate = onUpdate
    )
    HorizontalDivider()
    PrayerRemindersSubSection(
        draft = draft,
        hasLocation = hasLocation,
        onChange = { updated -> onUpdate { updated } }
    )
    HorizontalDivider()
    SalawatSubSection(
        draft = draft,
        onChange = { updated -> onUpdate { updated } }
    )
    HorizontalDivider()
    AzkarSubSection(
        draft = draft,
        hasLocation = hasLocation,
        onChange = { updated -> onUpdate { updated } },
        onSetAzkarDailyTasks = onSetAzkarDailyTasks
    )
}

@Composable
private fun PrayerTimesSubSection(
    draft: UserSettings,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val scope = rememberCoroutineScope()
    val latestOnUpdate by rememberUpdatedState(onUpdate)

    var isLocating by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showMadhabDialog by remember { mutableStateOf(false) }

    fun fetchLocation() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            val coords = try {
                currentCoarseLocation(context)
            } finally {
                isLocating = false
            }
            if (coords != null) {
                latestOnUpdate {
                    it.copy(
                        prayerLat = coords.first,
                        prayerLon = coords.second,
                        prayerPlaceName = "موقعي الحالي"
                    )
                }
            } else {
                notifier.show("تعذّر تحديد الموقع، تأكد من تفعيل خدمة الموقع أو اختر مدينة.")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchLocation()
        } else {
            notifier.show("لم يُمنح إذن الموقع؛ يمكنك اختيار مدينتك من القائمة.")
        }
    }

    val method = PrayerMethod.fromString(draft.prayerMethod)
    val madhab = AsrMadhab.fromString(draft.asrMadhab)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("مواقيت الصلاة")

        Text(
            text = draft.prayerPlaceName.ifBlank { "لم يُحدَّد الموقع" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (draft.prayerPlaceName.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
            color = if (draft.prayerPlaceName.isNotBlank()) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (hasCoarseLocationPermission(context)) {
                        fetchLocation()
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                enabled = !isLocating
            ) {
                if (isLocating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("حدّد موقعي")
            }

            TextButton(onClick = { showCityDialog = true }) {
                Text("اختر مدينة")
            }
        }

        val lat = draft.prayerLat
        val lon = draft.prayerLon
        if (lat != null && lon != null) {
            val today = remember { LocalDate.now() }
            val times = remember(today, lat, lon, method, madhab) {
                calculatePrayerTimes(
                    date = today,
                    latitude = lat,
                    longitude = lon,
                    method = method,
                    asrMadhab = madhab
                )
            }
            val items = listOf(
                "الفجر" to times.fajr,
                "الشروق" to times.sunrise,
                "الظهر" to times.dhuhr,
                "العصر" to times.asr,
                "المغرب" to times.maghrib,
                "العشاء" to times.isha
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (label, minuteOfDay) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatClock(minuteOfDay),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingChoiceRow(
            label = "طريقة الحساب",
            value = method.nameAr,
            onClick = { showMethodDialog = true }
        )

        SettingChoiceRow(
            label = "مذهب العصر",
            value = madhab.nameAr,
            onClick = { showMadhabDialog = true }
        )
    }

    if (showCityDialog) {
        CityPickerDialog(
            selectedName = draft.prayerPlaceName,
            onPick = { city ->
                onUpdate {
                    it.copy(
                        prayerLat = city.lat,
                        prayerLon = city.lon,
                        prayerPlaceName = city.nameAr
                    )
                }
                showCityDialog = false
            },
            onDismiss = { showCityDialog = false }
        )
    }

    if (showMethodDialog) {
        SingleChoiceDialog(
            title = "طريقة الحساب",
            options = PrayerMethod.entries,
            selected = method,
            labelOf = { it.nameAr },
            onSelect = { picked ->
                onUpdate { it.copy(prayerMethod = picked.name) }
                showMethodDialog = false
            },
            onDismiss = { showMethodDialog = false }
        )
    }

    if (showMadhabDialog) {
        SingleChoiceDialog(
            title = "مذهب العصر",
            options = AsrMadhab.entries,
            selected = madhab,
            labelOf = { it.nameAr },
            onSelect = { picked ->
                onUpdate { it.copy(asrMadhab = picked.name) }
                showMadhabDialog = false
            },
            onDismiss = { showMadhabDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerRemindersSubSection(
    draft: UserSettings,
    hasLocation: Boolean,
    onChange: (UserSettings) -> Unit
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("تذكير الصلاة")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("إشعار ثابت بالصلاة القادمة", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "يظهر دائمًا في الإشعارات بعدّاد للصلاة القادمة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = draft.prayerStatusNotification,
                onCheckedChange = { onChange(draft.copy(prayerStatusNotification = it)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("تفعيل تذكير الصلاة", style = MaterialTheme.typography.bodyMedium)
                if (!hasLocation) {
                    Text(
                        text = "حدّد موقعك أولًا",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = draft.prayerRemindersEnabled,
                onCheckedChange = { onChange(draft.copy(prayerRemindersEnabled = it)) },
                enabled = hasLocation
            )
        }

        if (draft.prayerRemindersEnabled && hasLocation) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Prayer.entries.forEach { prayer ->
                    val bitMask = 1 shl prayer.bit
                    val enabled = (draft.prayerEnabledMask and bitMask) != 0
                    FilterChip(
                        selected = enabled,
                        onClick = {
                            onChange(draft.copy(prayerEnabledMask = draft.prayerEnabledMask xor bitMask))
                        },
                        label = { Text(prayer.nameAr) },
                        colors = chipColors
                    )
                }
            }

            Text(
                text = "ذكّرني:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val leadOptions = listOf(
                0 to "في معادها",
                5 to "قبلها 5 د",
                10 to "10 د",
                15 to "15 د"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                leadOptions.forEach { (minutes, label) ->
                    FilterChip(
                        selected = draft.prayerLeadMinutes == minutes,
                        onClick = { onChange(draft.copy(prayerLeadMinutes = minutes)) },
                        label = { Text(label) },
                        colors = chipColors
                    )
                }
            }

            LoudSwitch(
                checked = draft.loudPrayer,
                label = "تذكير الصلاة والأذكار يرن كالمنبّه",
                onChange = { onChange(draft.copy(loudPrayer = it)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalawatSubSection(
    draft: UserSettings,
    onChange: (UserSettings) -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    val presets = listOf(
        15 to "كل 15 د",
        30 to "كل 30 د",
        60 to "كل ساعة",
        120 to "كل ساعتين"
    )
    val isCustom = presets.none { it.first == draft.salawatIntervalMinutes }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("الصلاة على النبي ﷺ")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "تذكير بالصلاة على النبي ﷺ",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = draft.salawatEnabled,
                onCheckedChange = { onChange(draft.copy(salawatEnabled = it)) }
            )
        }

        if (draft.salawatEnabled) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                presets.forEach { (minutes, label) ->
                    FilterChip(
                        selected = draft.salawatIntervalMinutes == minutes,
                        onClick = { onChange(draft.copy(salawatIntervalMinutes = minutes)) },
                        label = { Text(label) },
                        colors = chipColors
                    )
                }
                FilterChip(
                    selected = isCustom,
                    onClick = { showCustomDialog = true },
                    label = {
                        Text(if (isCustom) "مخصص (${draft.salawatIntervalMinutes} د)" else "مخصص")
                    },
                    colors = chipColors
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeButton(
                    label = "من",
                    hour = draft.salawatStartMinute / 60,
                    minute = draft.salawatStartMinute % 60,
                    modifier = Modifier.weight(1f)
                ) { h, m ->
                    onChange(draft.copy(salawatStartMinute = h * 60 + m))
                }
                TimeButton(
                    label = "إلى",
                    hour = draft.salawatEndMinute / 60,
                    minute = draft.salawatEndMinute % 60,
                    modifier = Modifier.weight(1f)
                ) { h, m ->
                    onChange(draft.copy(salawatEndMinute = h * 60 + m))
                }
            }

            LoudSwitch(
                checked = draft.loudSalawat,
                label = "يرن كالمنبّه",
                onChange = { onChange(draft.copy(loudSalawat = it)) }
            )
        }
    }

    if (showCustomDialog) {
        CustomIntervalDialog(
            initialMinutes = draft.salawatIntervalMinutes,
            onConfirm = { minutes ->
                onChange(draft.copy(salawatIntervalMinutes = minutes))
                showCustomDialog = false
            },
            onDismiss = { showCustomDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AzkarSubSection(
    draft: UserSettings,
    hasLocation: Boolean,
    onChange: (UserSettings) -> Unit,
    onSetAzkarDailyTasks: (Boolean) -> Unit
) {
    var showMorningOffsets by rememberSaveable { mutableStateOf(false) }
    var showEveningOffsets by rememberSaveable { mutableStateOf(false) }
    val offsetOptions = listOf(10, 20, 30, 45, 60)
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("الأذكار")

        if (!hasLocation) {
            Text(
                text = "محتاج تحديد الموقع",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أذكار الصباح",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "بعد الفجر بـ ${draft.morningAzkarAfterFajrMinutes} د",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showMorningOffsets = !showMorningOffsets }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = draft.morningAzkarEnabled,
                    onCheckedChange = { onChange(draft.copy(morningAzkarEnabled = it)) }
                )
            }
            AnimatedVisibility(visible = showMorningOffsets) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    offsetOptions.forEach { minutes ->
                        FilterChip(
                            selected = draft.morningAzkarAfterFajrMinutes == minutes,
                            onClick = { onChange(draft.copy(morningAzkarAfterFajrMinutes = minutes)) },
                            label = { Text("$minutes د") },
                            colors = chipColors
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أذكار المساء",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "بعد العصر بـ ${draft.eveningAzkarAfterAsrMinutes} د",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showEveningOffsets = !showEveningOffsets }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = draft.eveningAzkarEnabled,
                    onCheckedChange = { onChange(draft.copy(eveningAzkarEnabled = it)) }
                )
            }
            AnimatedVisibility(visible = showEveningOffsets) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    offsetOptions.forEach { minutes ->
                        FilterChip(
                            selected = draft.eveningAzkarAfterAsrMinutes == minutes,
                            onClick = { onChange(draft.copy(eveningAzkarAfterAsrMinutes = minutes)) },
                            label = { Text("$minutes د") },
                            colors = chipColors
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("أضفها للمهام اليومية", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "لو مفعّل: «✓ تم» في الإشعار يعلّمها منجزة في «اليوم»",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = draft.azkarAsDailyTasks,
                onCheckedChange = onSetAzkarDailyTasks
            )
        }
    }
}

@Composable
internal fun RemindersSection(
    draft: UserSettings,
    onChange: (UserSettings) -> Unit,
    onSendTest: (String) -> Unit
) {
    // 1. Daily quote
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("حكمة اليوم")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "إشعار حكمة اليوم",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (!draft.quoteNotificationsEnabled) {
                        "متوقفة"
                    } else if (draft.useRandomTimeForQuotes) {
                        "في وقت عشوائي بين ${formatClock(draft.quoteRandomStartHour, 0)} و${formatClock(draft.quoteRandomEndHour, 0)}"
                    } else {
                        "كل يوم ${formatClock(draft.quoteNotificationHour, draft.quoteNotificationMinute)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draft.quoteNotificationsEnabled,
                onCheckedChange = { onChange(draft.copy(quoteNotificationsEnabled = it)) }
            )
        }

        if (draft.quoteNotificationsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "استخدام نافذة وقت عشوائية في الصباح",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = draft.useRandomTimeForQuotes,
                    onCheckedChange = { onChange(draft.copy(useRandomTimeForQuotes = it)) }
                )
            }

            if (draft.useRandomTimeForQuotes) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeButton("من", draft.quoteRandomStartHour, 0, Modifier.weight(1f), wholeHours = true) { h, _ ->
                        onChange(draft.copy(quoteRandomStartHour = h))
                    }
                    TimeButton("إلى", draft.quoteRandomEndHour, 0, Modifier.weight(1f), wholeHours = true) { h, _ ->
                        onChange(draft.copy(quoteRandomEndHour = h))
                    }
                }
            } else {
                TimeButton("الوقت", draft.quoteNotificationHour, draft.quoteNotificationMinute, Modifier.fillMaxWidth()) { h, m ->
                    onChange(draft.copy(quoteNotificationHour = h, quoteNotificationMinute = m))
                }
            }

            LoudSwitch(draft.loudQuotes) { onChange(draft.copy(loudQuotes = it)) }
            FilledTonalButton(
                onClick = { onSendTest("quote") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تجربة إشعار حكمة اليوم الآن")
            }
        }
    }

    HorizontalDivider()

    // 2. Kinship (contacts) + WhatsApp message
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("صلة الرحم")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "إشعارات تذكير صلة الرحم المسائية",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (!draft.contactNotificationsEnabled) {
                        "متوقفة"
                    } else if (draft.useRandomTimeForContacts) {
                        "في وقت عشوائي بين ${formatClock(draft.contactRandomStartHour, 0)} و${formatClock(draft.contactRandomEndHour, 0)}"
                    } else {
                        "كل يوم ${formatClock(draft.contactNotificationHour, draft.contactNotificationMinute)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draft.contactNotificationsEnabled,
                onCheckedChange = { onChange(draft.copy(contactNotificationsEnabled = it)) }
            )
        }

        if (draft.contactNotificationsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "استخدام نافذة وقت عشوائية في المساء",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = draft.useRandomTimeForContacts,
                    onCheckedChange = { onChange(draft.copy(useRandomTimeForContacts = it)) }
                )
            }

            if (draft.useRandomTimeForContacts) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeButton("من", draft.contactRandomStartHour, 0, Modifier.weight(1f), wholeHours = true) { h, _ ->
                        onChange(draft.copy(contactRandomStartHour = h))
                    }
                    TimeButton("إلى", draft.contactRandomEndHour, 0, Modifier.weight(1f), wholeHours = true) { h, _ ->
                        onChange(draft.copy(contactRandomEndHour = h))
                    }
                }
            } else {
                TimeButton("الوقت", draft.contactNotificationHour, draft.contactNotificationMinute, Modifier.fillMaxWidth()) { h, m ->
                    onChange(draft.copy(contactNotificationHour = h, contactNotificationMinute = m))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("قريب مختلف كل يوم", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (draft.rotateContactsDaily) {
                            "التذكير ينتقل للقريب التالي حتى لو لم تُعلّم السابق"
                        } else {
                            "نفس القريب حتى تُعلّم أنك تواصلت معه"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.rotateContactsDaily,
                    onCheckedChange = { onChange(draft.copy(rotateContactsDaily = it)) }
                )
            }

            LoudSwitch(draft.loudContacts) { onChange(draft.copy(loudContacts = it)) }
            FilledTonalButton(
                onClick = { onSendTest("contact") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تجربة إشعار صلة الرحم الآن")
            }
        }

        OutlinedTextField(
            value = draft.whatsAppMessage,
            onValueChange = { onChange(draft.copy(whatsAppMessage = it)) },
            label = { Text("رسالة واتساب") },
            supportingText = { Text("اكتب {الاسم} ويتبدّل باسم القريب") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(
            onClick = { onChange(draft.copy(whatsAppMessage = DEFAULT_WHATSAPP_MESSAGE)) },
            enabled = draft.whatsAppMessage != DEFAULT_WHATSAPP_MESSAGE
        ) {
            Text("رجّع الافتراضية")
        }
    }

    HorizontalDivider()

    // 3. Missed-habit alerts
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("الانقطاع عن المهام اليومية")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تنبيهات الانقطاع عن المهام اليومية",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (!draft.habitAlertsEnabled) {
                        "متوقفة"
                    } else {
                        "تذكير ${formatClock(draft.habitAlertHour, draft.habitAlertMinute)} إذا انقطعت ${daysLabel(draft.habitMissedDays)} عن مهمة يومية"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draft.habitAlertsEnabled,
                onCheckedChange = { onChange(draft.copy(habitAlertsEnabled = it)) }
            )
        }

        if (draft.habitAlertsEnabled) {
            TimeButton("وقت التنبيه", draft.habitAlertHour, draft.habitAlertMinute, Modifier.fillMaxWidth()) { h, m ->
                onChange(draft.copy(habitAlertHour = h, habitAlertMinute = m))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ذكّرني إذا انقطعت", modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { onChange(draft.copy(habitMissedDays = (draft.habitMissedDays - 1).coerceAtLeast(1))) },
                    enabled = draft.habitMissedDays > 1
                ) { Icon(Icons.Default.Remove, contentDescription = "أقل") }
                Text(
                    text = daysLabel(draft.habitMissedDays),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { onChange(draft.copy(habitMissedDays = (draft.habitMissedDays + 1).coerceAtMost(30))) },
                    enabled = draft.habitMissedDays < 30
                ) { Icon(Icons.Default.Add, contentDescription = "أكثر") }
            }
            LoudSwitch(draft.loudHabits) { onChange(draft.copy(loudHabits = it)) }
            FilledTonalButton(
                onClick = { onSendTest("habit") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تجربة تنبيه المهام اليومية الآن")
            }
        }
    }
}

/** Chooses the sound of each kind of notification, and which reminders ring on the alarm volume. */
@Composable
internal fun NotificationSoundsCard(draft: UserSettings, onChange: (UserSettings) -> Unit) {
    val context = LocalContext.current
    val systemMode = draft.soundMode == "SYSTEM"
    val scope = rememberCoroutineScope()
    // Saveable: the picker is another activity, and ours may be recreated while it is open.
    var picking by rememberSaveable { mutableStateOf<NabdaChannels.Kind?>(null) }
    var dialogKind by rememberSaveable { mutableStateOf<NabdaChannels.Kind?>(null) }
    val hasFajrAdhan = remember(context) { BuiltInSounds.hasFajrAdhan(context) }
    val notifier = LocalNotifier.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val kind = picking ?: return@rememberLauncherForActivityResult
        picking = null
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            ?: return@rememberLauncherForActivityResult
        // A sound the app cannot read would be refused when a notification plays it.
        val readable = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
        if (!readable) {
            notifier.show("لا يمكن استخدام هذه النغمة، اختر نغمة أخرى")
            return@rememberLauncherForActivityResult
        }
        onChange(draft.copy(customSounds = draft.customSounds + (kind.name to uri.toString())))
    }

    fun launchRingtonePicker(kind: NabdaChannels.Kind, existingUri: Uri?) {
        picking = kind
        picker.launch(
            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(
                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                    RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM
                )
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, kind.nameAr)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
        )
    }

    fun testKind(kind: NabdaChannels.Kind) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            notifier.show("الإشعارات مقفولة لنَبضة")
            return
        }
        val currentDraft = draft
        scope.launch {
            withContext(Dispatchers.IO) {
                // Sync first so a sound or loud toggle changed moments ago is applied to the channel.
                NabdaChannels.syncFromSettings(context, currentDraft)
                NabdaChannels.sendTest(context, kind)
            }
            notifier.show("اتبعت إشعار تجربة")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("NABDA" to "أصوات نَبضة", "SYSTEM" to "صوت الهاتف للكل").forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = draft.soundMode == mode,
                    onClick = { onChange(draft.copy(soundMode = mode)) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                ) { Text(label) }
            }
        }
        Text(
            text = if (systemMode) {
                "كل الإشعارات بصوت إشعارات الهاتف، حتى الأذان والصلاة على النبي ﷺ."
            } else {
                "اضغط على أي نوع لتختار له نغمة نَبضة أو نغمة من الموبايل، و«جرّب» تسمعه زي الإشعار الحقيقي."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NabdaChannels.choosable.forEach { kind ->
            val group = BuiltInSounds.groupFor(kind)
            val available = remember(context, group) {
                if (group != null) BuiltInSounds.available(context, group) else emptyList()
            }
            val availableByKey = remember(available) { available.associateBy { it.entry.key } }
            val picked = draft.customSounds[kind.name]?.takeIf { it.isNotBlank() }
            val builtInKey = group?.let { BuiltInSounds.selectBuiltInKey(it, picked, availableByKey.keys) }
            val customUriString = if (systemMode) null else customRingtoneUriString(picked, builtInKey)
            val ringtoneTitle = rememberRingtoneTitle(customUriString)
            val soundName = when {
                systemMode -> "صوت الهاتف"
                builtInKey != null -> availableByKey[builtInKey]?.entry?.labelAr ?: "نغمة نَبضة"
                customUriString != null -> ringtoneTitle ?: "نغمة نَبضة"
                else -> "نغمة نَبضة"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val leadModifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .let { if (!systemMode) it.clickable { dialogKind = kind } else it }
                    .padding(vertical = 6.dp)
                Row(
                    modifier = leadModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(kind.nameAr, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = soundName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (systemMode) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
                TextButton(
                    onClick = { testKind(kind) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                ) {
                    Text("جرّب")
                }
            }
            if (!systemMode && kind == NabdaChannels.Kind.PRAYER && hasFajrAdhan) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أذان الفجر الخاص لصلاة الفجر",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = draft.fajrAdhanEnabled,
                        onCheckedChange = { onChange(draft.copy(fajrAdhanEnabled = it)) }
                    )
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

    val openKind = dialogKind
    if (!systemMode && openKind != null) {
        val openGroup = BuiltInSounds.groupFor(openKind)
        val available = remember(context, openGroup) {
            if (openGroup != null) BuiltInSounds.available(context, openGroup) else emptyList()
        }
        val availableKeys = remember(available) { available.mapTo(HashSet()) { it.entry.key } }
        val stored = draft.customSounds[openKind.name]?.takeIf { it.isNotBlank() }
        val selectedBuiltInKey = openGroup?.let { BuiltInSounds.selectBuiltInKey(it, stored, availableKeys) }
        val customUriString = customRingtoneUriString(stored, selectedBuiltInKey)
        val isCustomRingtone = customUriString != null
        val phoneRingtoneTitle = rememberRingtoneTitle(customUriString)
        SoundChoiceDialog(
            title = openKind.nameAr,
            available = available,
            nabdaSoundRes = openKind.soundOwner.soundRes,
            selectedBuiltInKey = selectedBuiltInKey,
            isNabdaSelected = selectedBuiltInKey == null && !isCustomRingtone,
            isPhoneSelected = isCustomRingtone,
            phoneRingtoneTitle = phoneRingtoneTitle,
            onSelectBuiltIn = { key ->
                onChange(draft.copy(customSounds = draft.customSounds + (openKind.name to key)))
                dialogKind = null
            },
            onSelectNabda = {
                onChange(draft.copy(customSounds = draft.customSounds + (openKind.name to BuiltInSounds.NABDA_TONE_KEY)))
                dialogKind = null
            },
            onPickFromPhone = {
                val existingUri = customUriString?.let(Uri::parse)
                dialogKind = null
                launchRingtonePicker(openKind, existingUri)
            },
            onDismiss = { dialogKind = null }
        )
    }
}

/** Returns the stored value only when it is a phone ringtone URI rather than a built-in key or Nabda tone. */
private fun customRingtoneUriString(stored: String?, builtInKey: String?): String? = when {
    builtInKey != null -> null
    stored == null || stored == BuiltInSounds.NABDA_TONE_KEY || BuiltInSounds.isBuiltInKey(stored) -> null
    else -> stored
}

@Composable
private fun rememberRingtoneTitle(uriString: String?): String? {
    val context = LocalContext.current
    // Reading a ringtone title touches the media store, so do it off the main thread.
    val title by produceState<String?>(null, uriString) {
        value = uriString?.let {
            withContext(Dispatchers.IO) {
                runCatching {
                    RingtoneManager.getRingtone(context, Uri.parse(it))?.getTitle(context)
                }.getOrNull()
            }
        }
    }
    return title
}

@Composable
private fun SoundChoiceDialog(
    title: String,
    available: List<BuiltInSounds.ResolvedSound>,
    nabdaSoundRes: Int,
    selectedBuiltInKey: String?,
    isNabdaSelected: Boolean,
    isPhoneSelected: Boolean,
    phoneRingtoneTitle: String?,
    onSelectBuiltIn: (String) -> Unit,
    onSelectNabda: () -> Unit,
    onPickFromPhone: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var playingKey by remember { mutableStateOf<String?>(null) }
    val playerHolder = remember { arrayOfNulls<MediaPlayer>(1) }

    fun stopPreview() {
        playingKey = null
        playerHolder[0]?.let { mp ->
            playerHolder[0] = null
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    fun togglePreview(key: String, resId: Int) {
        if (resId == 0) return
        if (playingKey == key) {
            stopPreview()
            return
        }
        stopPreview()
        runCatching {
            MediaPlayer.create(context, resId)?.apply {
                isLooping = false
                setOnCompletionListener { mp ->
                    if (playerHolder[0] === mp) {
                        playerHolder[0] = null
                        playingKey = null
                    }
                    runCatching { mp.release() }
                }
                setOnErrorListener { mp, _, _ ->
                    if (playerHolder[0] === mp) {
                        playerHolder[0] = null
                        playingKey = null
                    }
                    runCatching { mp.release() }
                    true
                }
                playerHolder[0] = this
                playingKey = key
                start()
            }
        }.onFailure { stopPreview() }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    AlertDialog(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        title = { Text(title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
            ) {
                items(available, key = { it.entry.key }) { sound ->
                    val isPlaying = playingKey == sound.entry.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                stopPreview()
                                onSelectBuiltIn(sound.entry.key)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedBuiltInKey == sound.entry.key,
                            onClick = {
                                stopPreview()
                                onSelectBuiltIn(sound.entry.key)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = sound.entry.labelAr,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { togglePreview(sound.entry.key, sound.resId) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "إيقاف المعاينة" else "معاينة"
                            )
                        }
                    }
                }
                item(key = "nabda_tone") {
                    val isPlaying = playingKey == BuiltInSounds.NABDA_TONE_KEY
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                stopPreview()
                                onSelectNabda()
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isNabdaSelected,
                            onClick = {
                                stopPreview()
                                onSelectNabda()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "نغمة نَبضة",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (nabdaSoundRes != 0) {
                            IconButton(
                                onClick = { togglePreview(BuiltInSounds.NABDA_TONE_KEY, nabdaSoundRes) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف المعاينة" else "معاينة"
                                )
                            }
                        }
                    }
                }
                item(key = "phone_ringtone") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                stopPreview()
                                onPickFromPhone()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isPhoneSelected,
                            onClick = {
                                stopPreview()
                                onPickFromPhone()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("نغمة من الموبايل…", style = MaterialTheme.typography.bodyLarge)
                            if (isPhoneSelected && !phoneRingtoneTitle.isNullOrBlank()) {
                                Text(
                                    text = phoneRingtoneTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = {
                stopPreview()
                onDismiss()
            }) { Text("إلغاء") }
        }
    )
}

@Composable
internal fun AppearanceSection(
    draft: UserSettings,
    onChange: (UserSettings) -> Unit,
    onImmediateChange: (UserSettings) -> Unit
) {
    // Day / night: follow the phone, or pin one.
    val modes = listOf("SYSTEM" to "تلقائي", "LIGHT" to "نهار", "DARK" to "ليل")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = draft.themeMode == mode,
                onClick = { onImmediateChange(draft.copy(themeMode = mode)) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                modifier = Modifier.testTag("theme_mode_$mode")
            ) { Text(label) }
        }
    }

    SectionSubTitle("الألوان")

    val night = when (draft.themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTheme.entries.chunked(3).forEach { rowThemes ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowThemes.forEach { theme ->
                    ThemeOption(
                        theme = theme,
                        night = night,
                        selected = AppTheme.fromId(draft.colorTheme) == theme,
                        onClick = { onImmediateChange(draft.copy(colorTheme = theme.name)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    HorizontalDivider()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("طيّ المهام المنجزة")
            Text(
                text = "تُجمع تحت سطر «المنجزة» إذا زادت عن مهمتين",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = draft.foldDoneTasks,
            onCheckedChange = { onChange(draft.copy(foldDoneTasks = it)) }
        )
    }
}

@Composable
internal fun AiSection(
    draft: UserSettings,
    isTestingAi: Boolean,
    onChange: (UserSettings) -> Unit,
    onTestConnection: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var showApiKey by remember { mutableStateOf(false) }
    val isOpenRouter = draft.normalizedProvider() == AiTaskAssistantService.PROVIDER_OPENROUTER
    val activeApiKey = if (isOpenRouter) draft.openRouterApiKey else draft.geminiApiKey

    Text(
        text = "اختر مزود الخدمة وأدخل مفتاح الخدمة لإضافة المهام بالصوت أو النص الذكي وترتيب أولوياتها تلقائياً",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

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
                onChange(
                    draft.copy(
                        aiProvider = AiTaskAssistantService.PROVIDER_GEMINI,
                        aiModelName = updatedModel
                    )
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
                onChange(
                    draft.copy(
                        aiProvider = AiTaskAssistantService.PROVIDER_OPENROUTER,
                        aiModelName = updatedModel
                    )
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

    OutlinedTextField(
        value = activeApiKey,
        onValueChange = { newValue ->
            onChange(
                if (isOpenRouter) {
                    draft.copy(openRouterApiKey = newValue)
                } else {
                    draft.copy(geminiApiKey = newValue)
                }
            )
        },
        label = {
            Text(if (isOpenRouter) "مفتاح OpenRouter" else "مفتاح Gemini")
        },
        placeholder = {
            Text(if (isOpenRouter) "sk-or-v1-..." else "AIzaSy...")
        },
        visualTransformation = if (showApiKey) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        // A password field, so the keyboard does not learn the key or suggest it elsewhere.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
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
                        scope.launch {
                            val clipText = clipboard.readText()?.trim().orEmpty()
                            if (clipText.isNotEmpty()) {
                                onChange(
                                    if (isOpenRouter) {
                                        draft.copy(openRouterApiKey = clipText)
                                    } else {
                                        draft.copy(geminiApiKey = clipText)
                                    }
                                )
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

    OutlinedTextField(
        value = draft.aiModelName,
        onValueChange = { onChange(draft.copy(aiModelName = it)) },
        label = { Text("اسم النموذج") },
        supportingText = {
            Text(
                if (isOpenRouter) {
                    "الافتراضي لـ OpenRouter: ${AiTaskAssistantService.DEFAULT_OPENROUTER_MODEL} أو openai/gpt-4o-mini"
                } else {
                    "الافتراضي لـ Gemini: ${AiTaskAssistantService.DEFAULT_GEMINI_MODEL}"
                }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_model_name_input"),
        singleLine = true
    )

    FilledTonalButton(
        onClick = onTestConnection,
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

@Composable
private fun SectionSubTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingChoiceRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CityPickerDialog(
    selectedName: String,
    onPick: (PrayerCity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختر مدينة") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(PrayerCities.all, key = { it.nameAr }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(city) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = city.nameAr == selectedName,
                            onClick = { onPick(city) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(city.nameAr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun CustomIntervalDialog(
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(initialMinutes) { mutableStateOf(initialMinutes.toString()) }
    val parsed = input.toIntOrNull()
    val valid = parsed != null && parsed in 5..720

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فترة التذكير بالدقائق") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { raw ->
                    input = buildString {
                        for (ch in raw) {
                            val d = Character.digit(ch, 10)
                            if (d in 0..9 && length < 3) append('0' + d)
                        }
                    }
                },
                label = { Text("عدد الدقائق") },
                supportingText = { Text("من 5 إلى 720 دقيقة") },
                isError = input.isNotEmpty() && !valid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (parsed != null) onConfirm(parsed) },
                enabled = valid
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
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
