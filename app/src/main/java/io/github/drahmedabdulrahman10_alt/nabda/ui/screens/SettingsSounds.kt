package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.notifications.BuiltInSounds
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaChannels
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                NabdaChannels.sendTest(context, kind, currentDraft)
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
