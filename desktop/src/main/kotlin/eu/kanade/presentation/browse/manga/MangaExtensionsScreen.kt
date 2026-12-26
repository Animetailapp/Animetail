package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.ExtensionsTab

@Composable
fun MangaExtensionsScreen(
    appState: DesktopAppState,
    searchQuery: String,
    refreshTrigger: Int,
    onOpenRepos: () -> Unit,
    onOpenDetails: (LoadedApkExtension, String?) -> Unit,
    onLanguagesAvailable: (List<String>) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
) {
    ExtensionsTab(
        appState = appState,
        mediaType = MediaType.MANGA,
        searchQuery = searchQuery,
        refreshTrigger = refreshTrigger,
        onOpenRepos = onOpenRepos,
        onOpenDetails = onOpenDetails,
        onLanguagesAvailable = onLanguagesAvailable,
        onLoadingChange = onLoadingChange,
    )
}
