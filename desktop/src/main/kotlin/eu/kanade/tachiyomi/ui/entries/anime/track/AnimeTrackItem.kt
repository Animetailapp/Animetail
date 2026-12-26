package eu.kanade.tachiyomi.ui.entries.anime.track

import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.track.DesktopTracker

data class AnimeTrackItem(
    val track: TrackItem?,
    val tracker: DesktopTracker,
)
