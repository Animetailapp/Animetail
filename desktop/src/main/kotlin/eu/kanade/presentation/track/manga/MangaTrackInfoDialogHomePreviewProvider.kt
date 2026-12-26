package eu.kanade.presentation.track.manga

import androidx.compose.ui.graphics.Color
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds

internal object MangaTrackInfoDialogHomePreviewProvider {
    val sampleEntries: List<MangaTrackUiEntry>
        get() = listOf(
            MangaTrackUiEntry(
                trackerId = TrackerIds.ANILIST,
                trackerName = "AniList",
                logoColor = Color(0xFF121923),
                track = TrackItem(
                    id = 2L,
                    mediaType = MediaType.MANGA,
                    entryId = 20L,
                    trackerId = TrackerIds.ANILIST,
                    remoteId = 118586L,
                    title = "Sousou no Frieren",
                    progress = 64.0,
                    totalCount = 140L,
                    status = 1L,
                    score = 9.0,
                ),
                statusLabel = "Reading",
                scoreDisplay = "9.0",
            ),
            MangaTrackUiEntry(
                trackerId = TrackerIds.MANGA_UPDATES,
                trackerName = "MangaUpdates",
                logoColor = Color(0xFF1465A8),
                track = null,
            ),
        )
}
