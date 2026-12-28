package eu.kanade.tachiyomi.data.track

import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.TmdbService
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.tachiyomi.data.track.anilist.AniListTracker
import eu.kanade.tachiyomi.data.track.bangumi.BangumiTracker
import eu.kanade.tachiyomi.data.track.comick.ComickTracker
import eu.kanade.tachiyomi.data.track.hikka.HikkaTracker
import eu.kanade.tachiyomi.data.track.jellyfin.JellyfinTracker
import eu.kanade.tachiyomi.data.track.kavita.KavitaTracker
import eu.kanade.tachiyomi.data.track.kitsu.KitsuTracker
import eu.kanade.tachiyomi.data.track.komga.KomgaTracker
import eu.kanade.tachiyomi.data.track.mangabaka.MangaBakaTracker
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdatesTracker
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeListTracker
import eu.kanade.tachiyomi.data.track.shikimori.ShikimoriTracker
import eu.kanade.tachiyomi.data.track.simkl.SimklTracker
import eu.kanade.tachiyomi.data.track.suwayomi.SuwayomiTracker
import eu.kanade.tachiyomi.data.track.tmdb.TmdbTracker
import eu.kanade.tachiyomi.data.track.trakt.TraktTracker
import okhttp3.MediaType.Companion.toMediaType

class TrackerManager(
    trackersList: List<Tracker> = emptyList(),
) {
    val trackers: List<Tracker> = trackersList

    val myAnimeList: Tracker get() = get(MY_ANIME_LIST) ?: error("MyAnimeList tracker not registered")
    val aniList: Tracker get() = get(ANILIST) ?: error("AniList tracker not registered")
    val kitsu: Tracker get() = get(KITSU) ?: error("Kitsu tracker not registered")
    val shikimori: Tracker get() = get(SHIKIMORI) ?: error("Shikimori tracker not registered")
    val bangumi: Tracker get() = get(BANGUMI) ?: error("Bangumi tracker not registered")
    val komga: Tracker get() = get(KOMGA) ?: error("Komga tracker not registered")
    val mangaUpdates: Tracker get() = get(MANGA_UPDATES) ?: error("MangaUpdates tracker not registered")
    val kavita: Tracker get() = get(KAVITA) ?: error("Kavita tracker not registered")
    val suwayomi: Tracker get() = get(SUWAYOMI) ?: error("Suwayomi tracker not registered")
    val hikka: Tracker get() = get(HIKKA) ?: error("Hikka tracker not registered")
    val comick: Tracker get() = get(COMICK) ?: error("Comick tracker not registered")
    val mangaBaka: Tracker get() = get(MANGABAKA) ?: error("MangaBaka tracker not registered")
    val simkl: Tracker get() = get(SIMKL) ?: error("Simkl tracker not registered")
    val jellyfin: Tracker get() = get(JELLYFIN) ?: error("Jellyfin tracker not registered")
    val tmdb: Tracker get() = get(TMDB) ?: error("TMDB tracker not registered")
    val trakt: Tracker get() = get(TRAKT) ?: error("Trakt tracker not registered")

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

        fun logoColorFor(trackerId: Long): Int = BaseTracker.logoColorFor(trackerId)
    }
}

fun buildAndroidTrackers(
    dependencies: TrackerDependencies,
    unifiedTrackerManager: UnifiedTrackerManager,
): List<Tracker> = unifiedTrackerManager.trackers.filterIsInstance<Tracker>()

fun buildAndroidTrackers(
    dependencies: TrackerDependencies,
    aniListService: AniListService = AniListService(dependencies.client),
    malService: MyAnimeListService = MyAnimeListService(dependencies.client),
    tmdbService: TmdbService = TmdbService(dependencies.client) { dependencies.settingsStore.current.tmdbApiKey },
): List<Tracker> {
    val jsonMime = "application/json; charset=utf-8".toMediaType()
    val statusLabels = BaseTracker::standardStatusLabels
    val client = dependencies.client
    val settings = dependencies.settingsStore
    return listOf(
        AniListTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        MyAnimeListTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        KitsuTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        ShikimoriTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        BangumiTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        KomgaTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        MangaUpdatesTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        KavitaTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        SuwayomiTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        HikkaTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        ComickTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        MangaBakaTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        SimklTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        JellyfinTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        TmdbTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
        TraktTracker(client, settings, aniListService, malService, tmdbService, jsonMime, statusLabels),
    )
}
