package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.TimeButton
import io.github.drahmedabdulrahman10_alt.nabda.util.daysLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock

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

    HorizontalDivider()

    // 4. Weekly summary
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionSubTitle("ملخص الأسبوع")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ملخص الأسبوع",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "كل خميس 9 بالليل: أنجزت كام، أطول سلسلة، ودقايق التركيز",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draft.weeklySummaryEnabled,
                onCheckedChange = { onChange(draft.copy(weeklySummaryEnabled = it)) }
            )
        }
    }
}
