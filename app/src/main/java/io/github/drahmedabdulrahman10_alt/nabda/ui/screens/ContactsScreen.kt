package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchPhoneDialer
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchWhatsAppChat
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState

/**
 * 5. Kinship & Contacts Management (`ContactsScreen`)
 */
@Composable
fun ContactsScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    modifier: Modifier = Modifier
) {
    val notifier = LocalNotifier.current
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<Contact?>(null) }

    val contacts = (uiState as? UiState.Success)?.data?.allContacts ?: emptyList()
    val whatsAppMessage = (uiState as? UiState.Success)?.data?.whatsAppMessage ?: DEFAULT_WHATSAPP_MESSAGE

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
                            text = "الأقارب المثبّتون (كالوالدين) يظهرون يومياً في قائمة المتابعة، بينما يتم التناوب تلقائياً على بقية الأقارب كل يوم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (contacts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "لم تضف أقارب بعد. أضف من تحب أن تتذكر التواصل معهم.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { showAddDialog = true }) { Text("أضف أول قريب") }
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
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!contact.isActive) {
                                    Text(
                                        text = "موقوف مؤقتًا",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = contact.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Filled pin = shown on «اليوم» every day; one tap pins or unpins.
                            IconButton(onClick = {
                                val pinned = !contact.isPinned
                                viewModel.updateContact(contact.copy(isPinned = pinned))
                                notifier.show(
                                    if (pinned) "«${contact.name}» بقى يظهر كل يوم"
                                    else "«${contact.name}» مش هيظهر كل يوم"
                                )
                            }) {
                                Icon(
                                    imageVector = if (contact.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (contact.isPinned) "مثبّت كل يوم — لمسة تشيله" else "ثبّته كل يوم",
                                    tint = if (contact.isPinned) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                if (!launchPhoneDialer(context, contact.phone)) {
                                    notifier.show("مفيش تطبيق اتصال على الموبايل")
                                }
                            }) {
                                Icon(
                                    Icons.Default.Call,
                                    contentDescription = "اتصال",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                if (!launchWhatsAppChat(context, contact.phone, contact.name, whatsAppMessage)) {
                                    notifier.show("واتساب مش متسطّب")
                                }
                            }) {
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
        var pickedName by remember(target) { mutableStateOf<String?>(null) }
        var isPinned by remember(target) { mutableStateOf(target?.isPinned ?: false) }
        var isPaused by remember(target) { mutableStateOf(target?.isActive == false) }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingContact = null
            },
            title = { Text(if (target == null) "إضافة قريب (صلة رحم)" else "تعديل بيانات القريب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Fills both fields from the phone's contacts; the picker grants access to the
                    // one number chosen, so no contacts permission is needed.
                    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
                        runCatching {
                            context.contentResolver.query(
                                uri,
                                arrayOf(
                                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                    ContactsContract.CommonDataKinds.Phone.NUMBER
                                ),
                                null, null, null
                            )?.use { c ->
                                if (c.moveToFirst()) {
                                    // A name typed by hand stays; one filled by an earlier pick follows the new pick.
                                    val picked = c.getString(0).orEmpty()
                                    if (name.isBlank() || name == pickedName) name = picked
                                    pickedName = picked
                                    phone = c.getString(1).orEmpty().filter { it.isDigit() || it == '+' }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                pickContact.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("اختيار من جهات الاتصال") }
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
                    if (target != null) {
                        // Pausing keeps the relative but leaves them out of the reminder and today's card.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("إيقاف مؤقت (لا يظهر في التذكير)")
                            Checkbox(
                                checked = isPaused,
                                onCheckedChange = { isPaused = it }
                            )
                        }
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
                                    isPinned = isPinned,
                                    isActive = !isPaused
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

