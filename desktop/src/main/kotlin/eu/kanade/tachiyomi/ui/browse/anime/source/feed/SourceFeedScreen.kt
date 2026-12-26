package eu.kanade.tachiyomi.ui.browse.anime.source.feed

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourceFeedScreen as PresentationSourceFeedScreen

@Composable
fun SourceFeedScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
) {
    PresentationSourceFeedScreen(appState = appState, source = source)
}
