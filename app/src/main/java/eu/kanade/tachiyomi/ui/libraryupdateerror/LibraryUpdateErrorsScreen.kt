package eu.kanade.tachiyomi.ui.libraryupdateerror

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.libraryupdateerror.LibraryUpdateErrorHeader
import eu.kanade.presentation.libraryupdateerror.LibraryUpdateErrorItem
import eu.kanade.tachiyomi.data.library.LibraryUpdateError
import kotlinx.collections.immutable.persistentListOf
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

/** The entries whose last library update failed, grouped by error. */
@Composable
fun LibraryUpdateErrorsScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<LibraryUpdateErrorsViewModel>()
    val loadedGroups by viewModel.groups.collectAsStateWithLifecycle()
    val groups = loadedGroups.orEmpty()
    val errorCount = groups.sumOf { it.errors.size }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.label_library_update_errors_count, errorCount),
                navigateUp = navigator::pop,
                actions = {
                    if (errorCount > 0) {
                        AppBarActions(
                            persistentListOf(
                                AppBar.OverflowAction(
                                    title = stringResource(TLMR.strings.action_clear_library_update_errors),
                                    onClick = viewModel::clear,
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (loadedGroups == null) {
            LoadingScreen(Modifier.padding(contentPadding))
            return@Scaffold
        }
        if (groups.isEmpty()) {
            EmptyScreen(
                stringRes = TLMR.strings.library_update_errors_empty,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        LazyColumn(contentPadding = contentPadding) {
            groups.forEach { group ->
                stickyHeader(key = "header-${group.message}") {
                    LibraryUpdateErrorHeader(message = group.message, count = group.errors.size)
                }
                items(group.errors, key = { "${it.type}-${it.entryId}" }) { error ->
                    LibraryUpdateErrorItem(
                        error = error,
                        onClick = {
                            navigator.push(
                                when (error.type) {
                                    LibraryUpdateError.EntryType.ANIME -> AnimeRoute(error.entryId)
                                    LibraryUpdateError.EntryType.MANGA -> MangaRoute(error.entryId)
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}
