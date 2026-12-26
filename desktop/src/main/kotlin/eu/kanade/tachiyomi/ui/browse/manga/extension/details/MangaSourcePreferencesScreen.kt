package eu.kanade.tachiyomi.ui.browse.manga.extension.details

import android.content.Context
import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.SourcePreferencesDialog
import eu.kanade.tachiyomi.source.Source

@Composable
fun MangaSourcePreferencesScreen(
    sourceName: String,
    mangaSource: Source,
    prefsContext: Context,
    appState: DesktopAppState? = null,
    onDismiss: () -> Unit,
) {
    SourcePreferencesDialog(
        sourceName = sourceName,
        animeSource = null,
        mangaSource = mangaSource,
        prefsContext = prefsContext,
        appState = appState,
        onDismiss = onDismiss,
    )
}
