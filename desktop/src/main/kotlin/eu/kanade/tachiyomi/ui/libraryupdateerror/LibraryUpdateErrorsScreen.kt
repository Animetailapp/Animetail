package eu.kanade.tachiyomi.ui.libraryupdateerror

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.formatRelativeDateTime
import eu.kanade.presentation.libraryupdateerror.LibraryUpdateErrorHeader
import eu.kanade.presentation.libraryupdateerror.LibraryUpdateErrorItemRow

@Composable
fun LibraryUpdateErrorsScreen(
    appState: DesktopAppState,
    modifier: Modifier = Modifier,
) {
    val viewModel = remember(appState) { LibraryUpdateErrorsViewModel(appState.extrasStore) }
    val state by viewModel.state.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current

    if (state.listedEntries.isEmpty()) {
        EmptyState(
            icon = Icons.Default.CheckCircle,
            title = stringRes("empty_screen", "No errors"),
            subtitle = stringRes("no_results_found", "No library update errors recorded."),
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = state.listedEntries,
            key = { entry ->
                when (entry) {
                    is ListedEntry.Header -> "h:${entry.message}"
                    is ListedEntry.Item -> "i:${entry.error.id}"
                }
            },
        ) { entry ->
            when (entry) {
                is ListedEntry.Header -> LibraryUpdateErrorHeader(
                    errorMessage = entry.message,
                    count = entry.count,
                )

                is ListedEntry.Item -> {
                    val err = entry.error
                    val timeLabel = if (err.timestamp > 0L) {
                        formatRelativeDateTime(err.timestamp, settings)
                    } else {
                        ""
                    }
                    LibraryUpdateErrorItemRow(
                        item = err,
                        selected = err.id in state.selectedIds,
                        timeLabel = timeLabel,
                        onToggleSelect = { viewModel.toggleSelected(err.id) },
                        onClick = {
                            val target = appState.sqlDelight.getEntryById(
                                err.entryId,
                                err.mediaType,
                                appState.extrasStore,
                            )
                            if (target != null) {
                                appState.push(DesktopRoute.Detail(target))
                            } else {
                                appState.showMessage(strings.getOrDefault("no_results_found", "Not found"))
                            }
                        },
                    )
                }
            }
        }
    }
}
