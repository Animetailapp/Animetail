package eu.kanade.presentation.library.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import eu.kanade.tachiyomi.data.library.LibraryUpdateKind
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.tail.TLMR

/**
 * Says in [snackbarHostState] when a manual update of [kind] found no entry to check, replacing the
 * "Updating…" message, with an action that checks every entry instead.
 */
@Composable
fun NothingDueSnackbarEffect(
    kind: LibraryUpdateKind,
    snackbarHostState: SnackbarHostState,
    onCheckEverything: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnCheckEverything by rememberUpdatedState(onCheckEverything)
    LaunchedEffect(kind, lifecycle) {
        // Listening only while visible: in the background the job sees no listener and shows a toast instead.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            context.appGraph.libraryJobProgress.nothingDue
                .filter { it == kind }
                .collectLatest {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = context.stringResource(TLMR.strings.library_update_nothing_due),
                        actionLabel = context.stringResource(TLMR.strings.library_menu_check_every_entry),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) currentOnCheckEverything()
                }
        }
    }
}
