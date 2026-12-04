package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

/** The text on the clipboard, or null if there is none. */
suspend fun Clipboard.readText(): String? =
    getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()

/** Puts plain [text] on the clipboard. */
suspend fun Clipboard.writeText(text: String) = setClipEntry(ClipEntry(ClipData.newPlainText("", text)))
