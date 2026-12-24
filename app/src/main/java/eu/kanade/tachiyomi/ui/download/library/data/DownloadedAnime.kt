package eu.kanade.tachiyomi.ui.download.library.data

import com.hippo.unifile.UniFile
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.anime.KeptOriginalVideo
import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import eu.kanade.tachiyomi.ui.download.library.domain.inPlaybackOrder
import eu.kanade.tachiyomi.ui.download.library.domain.visibleDownload
import eu.kanade.tachiyomi.ui.download.library.domain.visibleDownloads
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFiles
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.player.cast.DownloadedCastEpisode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.entries.anime.AnimeMapper.mapAnime
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager

internal class DownloadedAnime(
    private val db: AnimeDatabaseHandler,
    private val cache: AnimeDownloadCache,
    private val downloads: AnimeDownloadManager,
    private val sources: AnimeSourceManager,
    private val episodes: EpisodeRepository,
    private val getAnime: GetAnime,
    private val provider: AnimeDownloadProvider,
    private val setSeenStatus: SetSeenStatus,
) : DownloadedMedia {

    private val secretIds = db.secretAnimeIds()

    /** Files changed inside episode directories, which the download cache doesn't track. */
    private val episodeFileChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val indexing: StateFlow<Boolean> = cache.isInitializing

    override fun titles(): Flow<List<IndexedTitle>> = visibleDownloads(
        titles = db.subscribeToList { animesQueries.getAllAnime(::mapAnime) },
        changes = cache.changes.onStart { cache.awaitIndex() },
        secretIds = secretIds,
        id = Anime::id,
        parentId = Anime::parentId,
    ).map { titles ->
        val sourceNames = mutableMapOf<Long, String>()
        titles.mapNotNull { title ->
            val count = cache.getDownloadCount(title)
            if (count == 0) return@mapNotNull null
            val source = sourceNames.getOrPut(title.source) { sources.getOrStub(title.source).name }
            IndexedTitle(title.downloadedTitle(count, source), cache.getDownloadDirectory(title))
        }
    }

    override fun details(id: Long): Flow<DownloadedTitleDetails?> {
        val visibleTitle = visibleDownload(
            title = db.subscribeToOneOrNull { animesQueries.getAnimeById(id, ::mapAnime) }.distinctUntilChanged(),
            changes = merge(cache.changes, episodeFileChanges).onStart { cache.awaitIndex() },
            secretIds = secretIds,
            id = Anime::id,
            parentId = Anime::parentId,
        )
        val files = visibleTitle.map { title ->
            title ?: return@map null
            val source = sources.getOrStub(title.source)
            val indexed = title.downloadedTitle(cache.getDownloadCount(title), source.name)
            val files = readDownloadedFiles(cache.getDownloadDirectory(title), anime = true, includeDetails = true)
            TitleFiles(title, indexed.copy(bytes = files?.bytes), files)
        }
        return combine(files, flow { emitAll(episodes.getEpisodeByAnimeIdAsFlow(id)) }) { entry, items ->
            entry?.let { (title, card, files) ->
                val downloaded = items.inPlaybackOrder { it.sourceOrder }.mapNotNull { episode ->
                    if (!cache.isEpisodeDownloaded(
                            episode.name,
                            episode.scanlator,
                            episode.url,
                            title.title,
                            title.source,
                            false,
                        )
                    ) {
                        return@mapNotNull null
                    }
                    val names = provider.getValidEpisodeDirNames(episode.name, episode.scanlator, episode.url)
                    DownloadedItem(
                        id = episode.id,
                        sourceOrder = episode.sourceOrder,
                        name = episode.name,
                        scanlator = episode.scanlator,
                        finished = episode.seen,
                        bookmarked = episode.bookmark,
                        position = episode.lastSecondSeen,
                        previewUrl = episode.previewUrl,
                        number = episode.episodeNumber.takeIf { it.isFinite() && it >= 0 },
                        file = names.firstNotNullOfOrNull { files?.byName?.get(it) },
                    )
                }
                DownloadedTitleDetails(card, downloaded, title.description, title.genre.orEmpty())
            }
        }
    }

    override suspend fun readFiles(folder: UniFile, includeDetails: Boolean): DownloadedFiles? =
        readDownloadedFiles(folder, anime = true, includeDetails = includeDetails)

    override suspend fun isOnDisk(titleId: Long, itemId: Long): Boolean {
        val title = getAnime.await(titleId) ?: return false
        val item = episodes.getEpisodeById(itemId)?.takeIf { it.animeId == titleId } ?: return false
        return downloads.isEpisodeDownloaded(
            item.name,
            item.scanlator,
            item.url,
            title.title,
            title.source,
            skipCache = true,
        )
    }

    override suspend fun downloadedSelection(titleIds: List<Long>): Map<Long, List<Long>> =
        titleIds.associateWith { id ->
            val title = getAnime.await(id) ?: return@associateWith emptyList()
            episodes.getEpisodeByAnimeId(id).inPlaybackOrder { it.sourceOrder }.filter { episode ->
                downloads.isEpisodeDownloaded(
                    episode.name,
                    episode.scanlator,
                    episode.url,
                    title.title,
                    title.source,
                    skipCache = true,
                )
            }.map { it.id }
        }

    override suspend fun setFinished(selection: Map<Long, List<Long>>, finished: Boolean): Boolean {
        val selected = selection.mapValues { (_, items) -> items.toSet() }.flatMap { (title, items) ->
            episodes.getEpisodeByAnimeId(title).filter { it.id in items }
        }
        return setSeenStatus.await(finished, *selected.toTypedArray()) !is SetSeenStatus.Result.InternalError
    }

    override suspend fun setBookmarks(titleId: Long, ids: Set<Long>, bookmarked: Boolean) {
        val updates = episodes.getEpisodeByAnimeId(titleId).filter { it.id in ids }
            .map { EpisodeUpdate(it.id, bookmark = bookmarked) }
        episodes.updateAllEpisodes(updates)
    }

    override suspend fun updateFinished(titleId: Long, item: DownloadedItem): Boolean {
        val episode = episodes.getEpisodeById(item.id)?.takeIf { it.animeId == titleId } ?: return false
        return setSeenStatus.await(!item.finished, episode) !is SetSeenStatus.Result.InternalError
    }

    override suspend fun updateBookmark(titleId: Long, item: DownloadedItem): Boolean {
        val episode = episodes.getEpisodeById(item.id)?.takeIf { it.animeId == titleId } ?: return false
        episodes.updateEpisode(EpisodeUpdate(episode.id, bookmark = !item.bookmarked))
        return true
    }

    override suspend fun deleteSelection(selection: Map<Long, Set<Long>>) {
        for ((titleId, ids) in selection) {
            if (ids.isEmpty()) continue
            val title = getAnime.await(titleId) ?: continue
            val items = episodes.getEpisodeByAnimeId(titleId).filter { it.id in ids }
            downloads.deleteEpisodes(items, title, sources.getOrStub(title.source))
        }
    }

    /**
     * Leaves each of [ids] with only the [keep] video, for converted episodes whose original was kept.
     * Returns false when a file couldn't be changed.
     */
    suspend fun keepVideos(titleId: Long, ids: Set<Long>, keep: KeptVideo): Boolean {
        val title = getAnime.await(titleId) ?: return false
        val (_, dirs) = provider.findEpisodeDirs(
            episodes.getEpisodeByAnimeId(titleId).filter { it.id in ids },
            title,
            sources.getOrStub(title.source),
        )
        val kept = dirs.map { KeptOriginalVideo.keepOnly(it, keep) }.all { it }
        episodeFileChanges.tryEmit(Unit)
        return kept
    }

    override fun refresh() {
        cache.invalidateCache(notifyOnIndexStart = false)
    }

    override suspend fun awaitIndex() {
        cache.awaitIndex()
    }

    /** Opens each selected episode for casting or an external player, skipping the ones that can't be opened. */
    suspend fun castDownloads(selection: Map<Long, List<Long>>): List<DownloadedCastEpisode> {
        return selection.flatMap { (titleId, itemIds) ->
            if (itemIds.isEmpty()) return@flatMap emptyList()
            val anime = getAnime.await(titleId) ?: return@flatMap emptyList()
            val source = sources.getOrStub(anime.source)
            val byId = episodes.getEpisodeByAnimeId(titleId).associateBy { it.id }
            itemIds.distinct().mapNotNull { id ->
                val episode = byId[id] ?: return@mapNotNull null
                try {
                    DownloadedCastEpisode(anime, episode, downloads.buildVideo(source, anime, episode))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    logcat(LogPriority.WARN, error) { "Couldn't open downloaded episode: $id" }
                    null
                }
            }
        }
    }
}

private fun Anime.downloadedTitle(count: Int, sourceName: String) =
    DownloadedTitle(id, title, source, sourceName, favorite, asAnimeCover(), count, backdrop = this)
