package eu.kanade.tachiyomi.ui.entries.manga.track

import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.track.DesktopTracker

data class MangaTrackItem(
    val track: TrackItem?,
    val tracker: DesktopTracker,
)
