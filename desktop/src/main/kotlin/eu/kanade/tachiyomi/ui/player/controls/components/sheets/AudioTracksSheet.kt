package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.MpvTrack

/**
 * 1:1 desktop port of Android's `AudioTracksSheet` list content.
 */
@Composable
fun AudioTracksSheetList(
    tracks: List<MpvTrack>,
    onSelectTrack: (MpvTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tracks.forEach { track ->
            GenericTrackRow(
                track = track,
                selected = track.selected,
                onSelect = { onSelectTrack(track) },
            )
        }
    }
}
