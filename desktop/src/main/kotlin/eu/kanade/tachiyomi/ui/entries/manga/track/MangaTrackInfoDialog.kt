package eu.kanade.tachiyomi.ui.entries.manga.track

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.entries.anime.track.MultiTrackerDialog

@Composable
fun MangaTrackInfoDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    existingTracks: List<TrackItem>,
    onDismiss: () -> Unit,
) {
    MultiTrackerDialog(
        appState = appState,
        entry = entry,
        existingTracks = existingTracks,
        onDismiss = onDismiss,
    )
}
