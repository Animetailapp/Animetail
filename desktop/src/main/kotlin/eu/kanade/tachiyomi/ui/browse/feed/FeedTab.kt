package eu.kanade.tachiyomi.ui.browse.feed

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.FeedTab as PresentationFeedTab

@Composable
fun FeedTab(appState: DesktopAppState) {
    PresentationFeedTab(appState = appState)
}
