package eu.kanade.tachiyomi.ui.history

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.CancellationException

/**
 * Tells the user rows were removed and offers to undo it.
 *
 * Exactly one of [onUndo] and [onCommit] runs: undo when the action is tapped, commit when the snackbar
 * times out, is replaced by another one or its screen is left.
 */
suspend fun SnackbarHostState.showHistoryRemoved(
    message: String,
    undoLabel: String,
    onUndo: () -> Unit,
    onCommit: () -> Unit,
) {
    // A swipe right after another one must not queue behind the first snackbar.
    currentSnackbarData?.dismiss()
    val result = try {
        showSnackbar(message = message, actionLabel = undoLabel, duration = SnackbarDuration.Short)
    } catch (e: CancellationException) {
        onCommit()
        throw e
    }
    if (result == SnackbarResult.ActionPerformed) onUndo() else onCommit()
}
