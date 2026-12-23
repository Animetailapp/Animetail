package eu.kanade.tachiyomi.data.connections.discord

import android.content.Context
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.EnhancedTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack

private const val SIMKL_URL = "https://simkl.com"

/** The page of an entry in a tracker, for a button that anyone who sees the activity can open. */
data class TrackerLink(val trackerName: String, val url: String) {

    fun label(context: Context): String = context.getString(R.string.discord_view_on_tracker, trackerName)
}

internal fun List<AnimeTrack>.animeTrackerLink(trackerManager: TrackerManager): TrackerLink? =
    firstNotNullOfOrNull { trackerLink(trackerManager.get(it.trackerId), it.remoteUrl, it.private) }

internal fun List<MangaTrack>.mangaTrackerLink(trackerManager: TrackerManager): TrackerLink? =
    firstNotNullOfOrNull { trackerLink(trackerManager.get(it.trackerId), it.remoteUrl, it.private) }

private fun trackerLink(tracker: Tracker?, remoteUrl: String, private: Boolean): TrackerLink? {
    // Enhanced trackers are the user's own servers, their address must not be published
    if (tracker == null || tracker is EnhancedTracker || private) return null
    val url = publicTrackerUrl(tracker.id, remoteUrl) ?: return null
    return TrackerLink(tracker.name, url)
}

/** Simkl only stores the path of its pages. */
internal fun publicTrackerUrl(trackerId: Long, remoteUrl: String): String? {
    val url = if (trackerId == TrackerManager.SIMKL && remoteUrl.startsWith("/")) SIMKL_URL + remoteUrl else remoteUrl
    return url.toHttpUrlOrNull()?.toString()
}
