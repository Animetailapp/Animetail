package eu.kanade.tachiyomi.ui.browse.manga.extension.details

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MangaExtensionDetailsScreen as PresentationMangaExtensionDetailsScreen

@Composable
fun MangaExtensionDetailsScreen(
    appState: DesktopAppState,
    ext: LoadedApkExtension,
    storeName: String?,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
) {
    PresentationMangaExtensionDetailsScreen(
        appState = appState,
        ext = ext,
        storeName = storeName,
        onUninstall = onUninstall,
        onBack = onBack,
    )
}
