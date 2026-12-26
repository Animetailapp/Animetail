package eu.kanade.tachiyomi.data.track

import com.animetail.desktop.data.TrackerIds

class TrackerManager(
    trackersList: List<Tracker> = emptyList(),
) {
    val trackers: List<Tracker> = trackersList

    fun get(id: Long): Tracker? = trackers.firstOrNull { it.id == id }

    fun loggedInTrackers(): List<Tracker> = trackers.filter { it.isLoggedIn }

    fun hasLoggedInTrackers(): Boolean = trackers.any { it.isLoggedIn }

    companion object {
        const val MY_ANIME_LIST = TrackerIds.MY_ANIME_LIST
        const val ANILIST = TrackerIds.ANILIST
        const val KITSU = TrackerIds.KITSU
        const val SHIKIMORI = TrackerIds.SHIKIMORI
        const val BANGUMI = TrackerIds.BANGUMI
        const val KOMGA = TrackerIds.KOMGA
        const val MANGA_UPDATES = TrackerIds.MANGA_UPDATES
        const val KAVITA = TrackerIds.KAVITA
        const val SUWAYOMI = TrackerIds.SUWAYOMI
        const val HIKKA = TrackerIds.HIKKA
        const val SIMKL = TrackerIds.SIMKL
        const val TRAKT = TrackerIds.TRAKT
        const val TMDB = TrackerIds.TMDB
        const val JELLYFIN = TrackerIds.JELLYFIN
        const val COMICK = TrackerIds.COMICK
        const val MANGABAKA = TrackerIds.MANGA_BAKA
    }
}
