package eu.kanade.tachiyomi.ui.browse.anime.extension

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.ExtensionsTab

@Composable
fun AnimeExtensionsTab(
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
        mediaType = MediaType.ANIME,
        searchQuery = searchQuery,
        refreshTrigger = refreshTrigger,
        onOpenRepos = onOpenRepos,
        onOpenDetails = onOpenDetails,
        onLanguagesAvailable = onLanguagesAvailable,
        onLoadingChange = onLoadingChange,
    )
}
