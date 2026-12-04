package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.readText
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerCities
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerCity
import kotlinx.coroutines.launch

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
    val availableThemes = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AppTheme.entries
        } else {
            AppTheme.entries.filter { it != AppTheme.DYNAMIC }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        availableThemes.chunked(3).forEach { rowThemes ->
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
                repeat(3 - rowThemes.size) {
                    Spacer(modifier = Modifier.weight(1f))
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("يومك حوالين الصلاة")
            Text(
                text = "مهام اليوم تتقسم على أوقات الصلاة (محتاج موقعك)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = draft.prayerDayLayout,
            onCheckedChange = { onChange(draft.copy(prayerDayLayout = it)) }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("ترحيل تلقائي لبكرة")
            Text(
                text = "المهام اللي ما خلصتش تنتقل لليوم الجديد لوحدها بعد 12 بالليل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = draft.autoCarryUnfinished,
            onCheckedChange = { onChange(draft.copy(autoCarryUnfinished = it)) }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("اهتزاز خفيف عند إنجاز مهمة")
        }
        Switch(
            checked = draft.hapticFeedback,
            onCheckedChange = { onChange(draft.copy(hapticFeedback = it)) }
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

    HorizontalDivider()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("مساعد الأسبوع")
            Text(
                text = "يقترح خطة الأسبوع الجاي ويقسّم الهدف لخطوات. ما بيطبّقش حاجة غير لما تضغط «طبّق»",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = draft.weekAssistantEnabled,
            onCheckedChange = { onChange(draft.copy(weekAssistantEnabled = it)) },
            modifier = Modifier.testTag("week_assistant_enabled_switch")
        )
    }
}

@Composable
internal fun SectionSubTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun SettingChoiceRow(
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
internal fun CityPickerDialog(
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
internal fun <T> SingleChoiceDialog(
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
internal fun CustomIntervalDialog(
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
internal fun LoudSwitch(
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
    val colors = when {
        theme == AppTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (night) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        night -> theme.dark
        else -> theme.light
    }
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
