package eu.kanade.tachiyomi.ui.browse.anime.extension.details

import android.content.Context
import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.SourcePreferencesDialog
import eu.kanade.tachiyomi.animesource.AnimeSource

@Composable
fun AnimeSourcePreferencesScreen(
    sourceName: String,
    animeSource: AnimeSource,
    prefsContext: Context,
    appState: DesktopAppState? = null,
    onDismiss: () -> Unit,
) {
    SourcePreferencesDialog(
        sourceName = sourceName,
        animeSource = animeSource,
        mangaSource = null,
        prefsContext = prefsContext,
        appState = appState,
        onDismiss = onDismiss,
    )
}
