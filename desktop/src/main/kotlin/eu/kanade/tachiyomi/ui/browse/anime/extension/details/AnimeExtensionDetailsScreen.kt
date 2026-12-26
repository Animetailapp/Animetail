package eu.kanade.tachiyomi.ui.browse.anime.extension.details

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.ExtensionDetailsScreen

@Composable
fun AnimeExtensionDetailsScreen(
    appState: DesktopAppState,
    ext: LoadedApkExtension,
    storeName: String?,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
) {
    ExtensionDetailsScreen(
        appState = appState,
        ext = ext,
        storeName = storeName,
        onUninstall = onUninstall,
        onBack = onBack,
    )
}
