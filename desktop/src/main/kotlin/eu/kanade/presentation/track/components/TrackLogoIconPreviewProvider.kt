package eu.kanade.presentation.track.components

import androidx.compose.ui.graphics.Color
import com.animetail.desktop.data.TrackerIds

data class TrackLogoSample(
    val id: Long,
    val name: String,
    val logoColor: Color,
)

internal object TrackLogoIconPreviewProvider {
    val values: Sequence<TrackLogoSample>
        get() = sequenceOf(
            TrackLogoSample(
                id = TrackerIds.ANILIST,
                name = "AniList",
                logoColor = Color(0xFF121923),
            ),
            TrackLogoSample(
                id = TrackerIds.MY_ANIME_LIST,
                name = "MyAnimeList",
                logoColor = Color(0xFF2E51A2),
            ),
            TrackLogoSample(
                id = TrackerIds.KITSU,
                name = "Kitsu",
                logoColor = Color(0xFF332532),
            ),
        )
}
