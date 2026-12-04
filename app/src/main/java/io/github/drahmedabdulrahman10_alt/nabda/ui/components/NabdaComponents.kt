package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE

/**
 * Circular progress ring displaying completion percentage.
 */
@Composable
fun ProgressRing(
    progress: Float,
    percentText: String,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    strokeWidth: Dp = 6.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = percentText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Opens the dialer on [phone] (the call itself is left to the user). */
fun dialIntent(phone: String): Intent =
    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }

fun launchPhoneDialer(context: Context, phone: String): Boolean = try {
    context.startActivity(dialIntent(phone))
    true
} catch (_: Exception) {
    false
}

/** Fills a WhatsApp greeting [template] (falling back to the default when blank) with [name]. */
fun fillWhatsAppMessage(template: String, name: String): String {
    val base = template.ifBlank { DEFAULT_WHATSAPP_MESSAGE }
    return base.replace("{الاسم}", name.trim())
}

/** A WhatsApp chat with [phone], with a greeting to [name] ready to send. */
fun whatsAppIntent(
    context: Context,
    phone: String,
    name: String,
    template: String = DEFAULT_WHATSAPP_MESSAGE
): Intent {
    // wa.me needs the full international number in digits only, so local numbers are completed
    // with the country of the SIM (or of the device language when there is no SIM).
    val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
    val country = (telephony?.simCountryIso?.takeIf { it.isNotBlank() }
        ?: telephony?.networkCountryIso?.takeIf { it.isNotBlank() }
        ?: java.util.Locale.getDefault().country).uppercase()
    val e164 = android.telephony.PhoneNumberUtils.formatNumberToE164(phone, country) ?: phone
    val cleanPhone = e164.replace(Regex("[^0-9]"), "").removePrefix("00")
    val message = Uri.encode(fillWhatsAppMessage(template, name))
    return Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=$message")).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
}

fun launchWhatsAppChat(
    context: Context,
    phone: String,
    name: String,
    template: String = DEFAULT_WHATSAPP_MESSAGE
): Boolean = try {
    context.startActivity(whatsAppIntent(context, phone, name, template))
    true
} catch (_: Exception) {
    false
}
