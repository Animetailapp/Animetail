package eu.kanade.tachiyomi.data.watchparty.episode

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.source.local.entries.anime.isLocal

/** Whether an episode is in the device, where it plays without waiting for the network. */
@Inject
class PartyEpisodeDownload(
    private val downloadManager: AnimeDownloadManager,
    private val getAnime: GetAnime,
    private val getEpisode: GetEpisode,
) {
    sealed interface State {
        data object NotDownloaded : State
        data class Downloading(val percentage: Int) : State
        data object Downloaded : State
    }

    /** The files of the local source are always in the device. */
    suspend fun isInDevice(anime: Anime, episode: Episode): Boolean = withIOContext {
        anime.isLocal() || downloadManager.isEpisodeDownloaded(
            episode.name,
            episode.scanlator,
            episode.url,
            anime.title,
            anime.source,
            skipCache = true,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun state(animeId: Long, episodeId: Long): Flow<State> = downloadManager.queueState
        .map { queue -> queue.find { it.episode.id == episodeId } }
        .distinctUntilChanged()
        .flatMapLatest { download ->
            if (download == null) {
                flow { emit(storedState(animeId, episodeId)) }
            } else {
                combine(download.failureFlow, download.statusFlow, download.progressFlow) { failure, status, progress ->
                    when {
                        failure != null -> State.NotDownloaded
                        status == AnimeDownload.State.DOWNLOADED -> State.Downloaded
                        else -> State.Downloading(progress)
                    }
                }
            }
        }

    /** Goes before anything else in the download queue, as others are waiting. */
    suspend fun start(episodeId: Long) = downloadManager.startDownloadNow(episodeId)

    fun cancel(episodeId: Long) =
        downloadManager.cancelQueuedDownloads(downloadManager.queueState.value.filter { it.episode.id == episodeId })

    private suspend fun storedState(animeId: Long, episodeId: Long): State {
        val anime = getAnime.await(animeId) ?: return State.NotDownloaded
        val episode = getEpisode.await(episodeId) ?: return State.NotDownloaded
        return if (isInDevice(anime, episode)) State.Downloaded else State.NotDownloaded
    }
}
