package eu.kanade.domain.track.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetCustomAnimeInfo
import tachiyomi.domain.entries.anime.interactor.SetCustomAnimeInfo
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.model.CustomAnimeInfo
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.source.local.entries.anime.isLocal

/**
 * Shows the tracker's title, author, artist and description on a newly tracked anime. What the tracker doesn't have
 * keeps coming from the extension, and so do the genres, which some extensions use to tell the kind of entry apart.
 */
@Inject
class FillCustomAnimeInfoFromTracker(
    private val trackPreferences: TrackPreferences,
    private val getAnime: GetAnime,
    private val getCustomAnimeInfo: GetCustomAnimeInfo,
    private val setCustomAnimeInfo: SetCustomAnimeInfo,
    private val updateAnime: UpdateAnime,
    private val downloadManager: AnimeDownloadManager,
) {

    @Suppress("TooGenericExceptionCaught")
    suspend fun await(tracker: AnimeTracker, track: AnimeTrack) {
        if (!trackPreferences.useTrackerInfo.get()) return
        val anime = getAnime.await(track.animeId) ?: return
        // Only library entries show custom info
        if (!anime.favorite || anime.isLocal()) return

        try {
            val metadata = tracker.getAnimeMetadata(track) ?: return
            val info = metadata.fillMissing(anime.id, getCustomAnimeInfo.get(anime.id))
            // The download folder is named after the title shown
            info.title?.let { downloadManager.renameAnime(anime, it) }
            setCustomAnimeInfo.set(info)
            // The custom info lives outside the database, so touch the row for the open screens to reload it
            updateAnime.await(AnimeUpdate(id = anime.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Trackers without metadata throw NotImplementedError
            logcat(LogPriority.WARN, e) { "Could not get the tracker info for anime ${anime.id}" }
        }
    }
}

/** Keeps every field the user already edited. */
internal fun TrackAnimeMetadata.fillMissing(animeId: Long, current: CustomAnimeInfo?): CustomAnimeInfo {
    return CustomAnimeInfo(
        id = animeId,
        title = current?.title ?: title?.takeIf { it.isNotBlank() },
        author = current?.author ?: authors?.takeIf { it.isNotBlank() },
        artist = current?.artist ?: artists?.takeIf { it.isNotBlank() },
        description = current?.description ?: description?.takeIf { it.isNotBlank() },
        genre = current?.genre,
        status = current?.status,
    )
}
