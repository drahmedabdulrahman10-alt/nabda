package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.TimeButton
import io.github.drahmedabdulrahman10_alt.nabda.util.AsrMadhab
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerMethod
import io.github.drahmedabdulrahman10_alt.nabda.util.calculatePrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.currentCoarseLocation
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.hasCoarseLocationPermission
import java.time.LocalDate
import kotlinx.coroutines.launch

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

            if (draft.loudSalawat) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("يُسمع حتى في الصامت", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "بيشتغل على صوت المنبّه، ومش هيشتغل لو «عدم الإزعاج» قافل المنبهات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = draft.salawatAudibleOnSilent,
                        onCheckedChange = { onChange(draft.copy(salawatAudibleOnSilent = it)) }
                    )
                }
            }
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
