package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Quote
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchPhoneDialer
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchWhatsAppChat
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AmiriFontFamily
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.PinnedContactStatusUi

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RemindersBlock(
    quote: Quote,
    suggestedContact: Contact?,
    pinnedContacts: List<PinnedContactStatusUi>,
    whatsAppMessage: String,
    onContactDone: (Contact) -> Unit,
    onTogglePinned: (PinnedContactStatusUi) -> Unit,
    onPinnedContacted: (PinnedContactStatusUi) -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    var quoteExpanded by rememberSaveable(quote.id) { mutableStateOf(false) }
    // The quote stays first on the screen; relatives get their own box under it.
    Column {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { quoteExpanded = !quoteExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Default.FormatQuote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quote.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                        maxLines = if (quoteExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (quoteExpanded && !quote.author.isNullOrBlank()) {
                        Text(
                            text = quote.author,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    if (suggestedContact != null || pinnedContacts.isNotEmpty()) Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            if (suggestedContact != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "صِل اليوم: ${suggestedContact.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // Calling or messaging from here counts as keeping in touch (with "تراجع").
                    IconButton(onClick = {
                        if (launchPhoneDialer(context, suggestedContact.phone)) {
                            onContactDone(suggestedContact)
                        } else {
                            notifier.show("مفيش تطبيق اتصال على الموبايل")
                        }
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال")
                    }
                    IconButton(
                        onClick = {
                            if (launchWhatsAppChat(context, suggestedContact.phone, suggestedContact.name, whatsAppMessage)) {
                                onContactDone(suggestedContact)
                            } else {
                                notifier.show("واتساب مش متسطّب")
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "رسالة واتساب")
                    }
                    IconButton(onClick = { onContactDone(suggestedContact) }) {
                        Icon(Icons.Default.Check, contentDescription = "تم التواصل")
                    }
                }
            }
            if (pinnedContacts.isNotEmpty()) {
                for ((index, item) in pinnedContacts.withIndex()) {
                    if (index > 0 || suggestedContact != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    PinnedContactRow(
                        item = item,
                        whatsAppMessage = whatsAppMessage,
                        onContacted = { onPinnedContacted(item) },
                        onToggle = { onTogglePinned(item) }
                    )
                }
            }
        }
    }
    }
}

/** A pinned relative: call and WhatsApp right here (either counts as keeping in touch today), and a ✓. */
@Composable
private fun PinnedContactRow(
    item: PinnedContactStatusUi,
    whatsAppMessage: String,
    onContacted: () -> Unit,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val contact = item.contact
    val done = item.isCompletedOnSelectedDay
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp)
    ) {
        Icon(
            Icons.Default.PushPin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (done) {
                Text(
                    text = "وصلته النهارده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Marked only when the dialer or WhatsApp actually opened.
        IconButton(onClick = {
            if (launchPhoneDialer(context, contact.phone)) onContacted()
            else notifier.show("مفيش تطبيق اتصال على الموبايل")
        }) {
            Icon(Icons.Default.Call, contentDescription = "اتصال بـ ${contact.name}", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = {
            if (launchWhatsAppChat(context, contact.phone, contact.name, whatsAppMessage)) onContacted()
            else notifier.show("واتساب مش متسطّب")
        }) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب ${contact.name}")
        }
        IconButton(onClick = onToggle) {
            if (done) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "وصلته — لمسة تلغي",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    Icons.Outlined.Circle,
                    contentDescription = "علّم إنك وصلته",
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
