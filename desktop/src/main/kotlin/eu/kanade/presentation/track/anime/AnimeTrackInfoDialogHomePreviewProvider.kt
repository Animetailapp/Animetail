package eu.kanade.presentation.track.anime

import androidx.compose.ui.graphics.Color
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds

internal object AnimeTrackInfoDialogHomePreviewProvider {
    val sampleEntries: List<AnimeTrackUiEntry>
        get() = listOf(
            AnimeTrackUiEntry(
                trackerId = TrackerIds.ANILIST,
                trackerName = "AniList",
                logoColor = Color(0xFF121923),
                track = TrackItem(
                    id = 1L,
                    mediaType = MediaType.ANIME,
                    entryId = 10L,
                    trackerId = TrackerIds.ANILIST,
                    remoteId = 154587L,
                    title = "Sousou no Frieren",
                    progress = 12.0,
                    totalCount = 28L,
                    status = 1L,
                    score = 9.0,
                ),
                statusLabel = "Watching",
                scoreDisplay = "9.0",
            ),
            AnimeTrackUiEntry(
                trackerId = TrackerIds.MY_ANIME_LIST,
                trackerName = "MyAnimeList",
                logoColor = Color(0xFF2E51A2),
                track = null,
            ),
        )
}
