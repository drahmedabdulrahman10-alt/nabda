package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shows short messages at the bottom of the app, optionally with a "تراجع" action so that
 * deletes and moves can be undone instead of confirmed up front.
 */
class Notifier(
    private val hostState: SnackbarHostState,
    private val scope: CoroutineScope
) {
    fun show(message: String, onUndo: (() -> Unit)? = null) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            if (onUndo == null) {
                hostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
                return@launch
            }
            // "تراجع" stays a little longer than a plain message (about 6 seconds instead of 4).
            val timeout = launch {
                delay(UNDO_MILLIS)
                hostState.currentSnackbarData?.dismiss()
            }
            val result = hostState.showSnackbar(
                message = message,
                actionLabel = "تراجع",
                duration = SnackbarDuration.Indefinite
            )
            timeout.cancel()
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    private companion object {
        const val UNDO_MILLIS = 6_000L
    }
}

val LocalNotifier = staticCompositionLocalOf<Notifier> { error("Notifier is not provided") }

/** Shows each new [message] from a ViewModel with the app's [Notifier], then [clear]s it. */
@Composable
fun ShowMessages(message: StateFlow<String?>, clear: () -> Unit) {
    val notifier = LocalNotifier.current
    val text by message.collectAsStateWithLifecycle()
    LaunchedEffect(text) {
        text?.let {
            notifier.show(it)
            clear()
        }
    }
}
