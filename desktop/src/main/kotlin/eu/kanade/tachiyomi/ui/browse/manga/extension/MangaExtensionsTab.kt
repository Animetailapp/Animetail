package eu.kanade.tachiyomi.ui.browse.manga.extension

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MangaExtensionsScreen

@Composable
fun MangaExtensionsTab(
    appState: DesktopAppState,
    searchQuery: String,
    refreshTrigger: Int,
    onOpenRepos: () -> Unit,
    onOpenDetails: (LoadedApkExtension, String?) -> Unit,
    onLanguagesAvailable: (List<String>) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
) {
    MangaExtensionsScreen(
        appState = appState,
        searchQuery = searchQuery,
        refreshTrigger = refreshTrigger,
        onOpenRepos = onOpenRepos,
        onOpenDetails = onOpenDetails,
        onLanguagesAvailable = onLanguagesAvailable,
        onLoadingChange = onLoadingChange,
    )
}
