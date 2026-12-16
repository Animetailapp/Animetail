package eu.kanade.tachiyomi.ui.download

import android.content.Context
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadProvider
import eu.kanade.tachiyomi.ui.player.cast.DownloadedCastEpisode
import eu.kanade.tachiyomi.util.storage.DiskUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.core.archive.archiveReader
import tachiyomi.core.common.storage.displayablePath
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.entries.anime.AnimeMapper.mapAnime
import tachiyomi.data.entries.manga.MangaMapper.mapManga
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.storage.service.StorageManager
import java.util.concurrent.ConcurrentHashMap

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
internal class DownloadedTitlesViewModel(
    private val animeDb: AnimeDatabaseHandler,
    private val mangaDb: MangaDatabaseHandler,
    private val animeCache: AnimeDownloadCache,
    private val mangaCache: MangaDownloadCache,
    private val animeDownloads: AnimeDownloadManager,
    private val mangaDownloads: MangaDownloadManager,
    private val animeSources: AnimeSourceManager,
    private val mangaSources: MangaSourceManager,
    private val episodes: EpisodeRepository,
    private val chapters: ChapterRepository,
    private val getAnime: GetAnime,
    private val getManga: GetManga,
    private val animeProvider: AnimeDownloadProvider,
    private val mangaProvider: MangaDownloadProvider,
    private val storageManager: StorageManager,
    private val context: Context,
    private val setSeenStatus: SetSeenStatus,
    private val setReadStatus: SetReadStatus,
) : ViewModel() {

    val queueSize = combine(animeDownloads.queueState, mangaDownloads.queueState) { anime, manga ->
        anime.size + manga.size
    }

    private val videoDurations = LruCache<Pair<Uri, Long>, Long>(256)
    private val videoMetadataCache = LruCache<Pair<Uri, Long>, DownloadedVideoMetadata>(128)
    private val chapterPageCounts = LruCache<Pair<Uri, Long>, Int>(128)
    private val thumbnails = DownloadThumbnails(context)
    private val metadataDispatcher = Dispatchers.IO.limitedParallelism(2)

    private val secretAnimeIds = animeDb.subscribeToList { animes_categoriesQueries.getSecretAnimeIds() }
        .map { it.toSet() }
        .distinctUntilChanged()
    private val secretMangaIds = mangaDb.subscribeToList { manga_categoryQueries.getSecretMangaIds() }
        .map { it.toSet() }
        .distinctUntilChanged()

    private val reloads = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val measuredFolders = ConcurrentHashMap<Uri, MeasuredFolder>()
    private val animeCatalog = animeTitles().toCatalog(anime = true).asDownloadsState()
    private val mangaCatalog = mangaTitles().toCatalog(anime = false).asDownloadsState()
    private val titleDetails = object : LinkedHashMap<Pair<Boolean, Long>, OpenTitle>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Boolean, Long>, OpenTitle>): Boolean {
            if (size <= MAX_OPEN_TITLES) return false
            eldest.value.scope.cancel()
            return true
        }
    }

    fun titles(anime: Boolean): StateFlow<DownloadsState<DownloadCatalog>> = if (anime) animeCatalog else mangaCatalog

    /**
     * Each title stays subscribed like the catalog, but only the last [MAX_OPEN_TITLES] opened: every subscription
     * reads its folder again on each change of the downloads.
     */
    fun details(anime: Boolean, id: Long): StateFlow<DownloadsState<DownloadedTitleDetails?>> =
        titleDetails.getOrPut(anime to id) {
            val scope = viewModelScope + SupervisorJob(viewModelScope.coroutineContext.job)
            OpenTitle(scope, (if (anime) animeDetails(id) else mangaDetails(id)).asDownloadsState(scope))
        }.state

    /** Loads the downloads again after an error. */
    fun retry() {
        reloads.tryEmit(Unit)
    }

    /**
     * Keeps the last state while a screen is covered by the player or recreated, so coming back doesn't go through the
     * loading screen. It stays subscribed meanwhile: an entry made secret then must not show up again, even briefly.
     */
    private fun <T> Flow<T>.asDownloadsState(
        scope: CoroutineScope = viewModelScope,
    ): StateFlow<DownloadsState<T>> = reloads
        .onStart { emit(Unit) }
        .flatMapLatest {
            map<T, DownloadsState<T>> { DownloadsState.Ready(it) }
                .catch { error ->
                    logcat(LogPriority.ERROR, error)
                    emit(DownloadsState.Failed)
                }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.Lazily, DownloadsState.Loading)

    /** Adds the size of each folder, measuring only the ones that changed and showing the last known size meanwhile. */
    private fun Flow<List<IndexedTitle>>.toCatalog(anime: Boolean): Flow<DownloadCatalog> =
        distinctUntilChanged().transformLatest { entries ->
            val volume = downloadVolume()
            val outdated = entries.filter { entry ->
                entry.folder != null && measuredFolders[entry.folder.uri]?.isCurrent(entry) != true
            }
            val measuring = outdated.any { it.folder?.uri?.let(measuredFolders::containsKey) == false }
            emit(DownloadCatalog(entries.map(::withMeasuredSize), volume, measuring))
            if (outdated.isEmpty()) return@transformLatest

            outdated.distinctBy { it.folder?.uri }.forEach { entry ->
                val folder = entry.folder ?: return@forEach
                val files = readDownloadedFiles(folder, anime, includeDetails = false)
                measuredFolders[folder.uri] =
                    MeasuredFolder(folder, entry.title.count, files?.bytes, files?.latestModifiedAt ?: 0L)
            }
            emit(DownloadCatalog(entries.map(::withMeasuredSize), volume, measuring = false))
        }

    private fun withMeasuredSize(entry: IndexedTitle): DownloadedTitle {
        val uri = entry.folder?.uri ?: return entry.title
        val measured = measuredFolders[uri]
        return entry.title.copy(
            bytes = measured?.bytes,
            folderUri = uri,
            latestModifiedAt = measured?.latestModifiedAt ?: 0L,
        )
    }

    private fun downloadVolume(): DownloadVolume? = storageManager.getDownloadsDirectory()?.let {
        DownloadVolume(
            path = it.displayablePath,
            availableBytes = DiskUtil.getAvailableStorageSpace(it).takeIf { bytes -> bytes >= 0 },
            totalBytes = DiskUtil.getTotalStorageSpace(it).takeIf { bytes -> bytes > 0 },
        )
    }

    private fun animeTitles() = combine(
        animeDb.subscribeToList { animesQueries.getAllAnime(::mapAnime) },
        animeCache.changes.onStart { animeCache.awaitIndex() },
        secretAnimeIds,
    ) { titles, _, secretIds ->
        val sources = mutableMapOf<Long, String>()
        titles.mapNotNull { title ->
            if (!isDownloadVisible(title.id, secretIds, title.parentId)) return@mapNotNull null
            val count = animeCache.getDownloadCount(title)
            if (count == 0) return@mapNotNull null
            val source = sources.getOrPut(title.source) { animeSources.getOrStub(title.source).name }
            IndexedTitle(title.downloadedTitle(count, source), animeCache.getDownloadDirectory(title))
        }
    }

    private fun mangaTitles() = combine(
        mangaDb.subscribeToList { mangaQueries.getAllManga(::mapManga) },
        mangaCache.changes.onStart { mangaCache.awaitIndex() },
        secretMangaIds,
    ) { titles, _, secretIds ->
        val sources = mutableMapOf<Long, String>()
        titles.mapNotNull { title ->
            if (!isDownloadVisible(title.id, secretIds)) return@mapNotNull null
            val count = mangaCache.getDownloadCount(title)
            if (count == 0) return@mapNotNull null
            val source = sources.getOrPut(title.source) { mangaSources.getOrStub(title.source).name }
            IndexedTitle(title.downloadedTitle(count, source), mangaCache.getDownloadDirectory(title))
        }
    }

    private fun animeDetails(id: Long): Flow<DownloadedTitleDetails?> {
        val files = combine(
            animeDb.subscribeToOneOrNull { animesQueries.getAnimeById(id, ::mapAnime) }.distinctUntilChanged(),
            animeCache.changes.onStart { animeCache.awaitIndex() },
            secretAnimeIds,
        ) { title, _, secretIds ->
            if (title == null || !isDownloadVisible(title.id, secretIds, title.parentId)) return@combine null
            val source = animeSources.getOrStub(title.source)
            val indexed = title.downloadedTitle(animeCache.getDownloadCount(title), source.name)
            val files = readDownloadedFiles(animeCache.getDownloadDirectory(title), anime = true, includeDetails = true)
            TitleFiles(title, indexed.copy(bytes = files?.bytes), files)
        }
        return combine(files, flow { emitAll(episodes.getEpisodeByAnimeIdAsFlow(id)) }) { entry, items ->
            entry?.let { (title, card, files) ->
                val downloaded = items.sortedByDescending { it.sourceOrder }.mapNotNull { episode ->
                    if (!animeCache.isEpisodeDownloaded(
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
                    val names = animeProvider.getValidEpisodeDirNames(episode.name, episode.scanlator, episode.url)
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

    private fun mangaDetails(id: Long): Flow<DownloadedTitleDetails?> {
        val files = combine(
            mangaDb.subscribeToOneOrNull { mangaQueries.getMangaById(id, ::mapManga) }.distinctUntilChanged(),
            mangaCache.changes.onStart { mangaCache.awaitIndex() },
            secretMangaIds,
        ) { title, _, secretIds ->
            if (title == null || !isDownloadVisible(title.id, secretIds)) return@combine null
            val source = mangaSources.getOrStub(title.source)
            val indexed = title.downloadedTitle(mangaCache.getDownloadCount(title), source.name)
            val files =
                readDownloadedFiles(mangaCache.getDownloadDirectory(title), anime = false, includeDetails = true)
            TitleFiles(title, indexed.copy(bytes = files?.bytes), files)
        }
        return combine(files, chapters.getChapterByMangaIdAsFlow(id)) { entry, items ->
            entry?.let { (title, card, files) ->
                val downloaded = items.sortedByDescending { it.sourceOrder }.mapNotNull { chapter ->
                    if (!mangaCache.isChapterDownloaded(
                            chapter.name,
                            chapter.scanlator,
                            chapter.url,
                            title.title,
                            title.source,
                        )
                    ) {
                        return@mapNotNull null
                    }
                    val names = mangaProvider.getValidChapterDirNames(chapter.name, chapter.scanlator, chapter.url)
                    DownloadedItem(
                        id = chapter.id,
                        sourceOrder = chapter.sourceOrder,
                        name = chapter.name,
                        scanlator = chapter.scanlator,
                        finished = chapter.read,
                        bookmarked = chapter.bookmark,
                        position = chapter.lastPageRead,
                        number = chapter.chapterNumber.takeIf { it.isFinite() && it >= 0 },
                        file = names.firstNotNullOfOrNull { files?.byName?.get(it) },
                    )
                }
                DownloadedTitleDetails(card, downloaded, title.description, title.genre.orEmpty())
            }
        }
    }

    suspend fun videoDuration(file: DownloadedFile): Long? {
        val uri = file.videoUri ?: return null
        val key = uri to file.modifiedAt
        videoDurations.get(key)?.let { return it }
        return withContext(metadataDispatcher) {
            readVideoDuration(context, uri)?.also { videoDurations.put(key, it) }
        }
    }

    suspend fun videoMetadata(file: DownloadedFile): DownloadedVideoMetadata? {
        val uri = file.videoUri ?: return null
        val key = uri to file.modifiedAt
        videoMetadataCache.get(key)?.let { return it }
        return withContext(metadataDispatcher) {
            readOrNull { readVideoMetadata(context, uri, file.fileName) }?.also { videoMetadataCache.put(key, it) }
        }
    }

    suspend fun chapterPageCount(file: DownloadedFile): Int? {
        file.pageCount?.let { return it }
        val uri = file.archiveUri ?: return null
        val key = uri to file.modifiedAt
        chapterPageCounts.get(key)?.let { return it }
        return withContext(metadataDispatcher) {
            val count = readOrNull {
                val archiveFile = UniFile.fromUri(context, uri) ?: return@readOrNull null
                val coroutineContext = currentCoroutineContext()
                archiveFile.archiveReader(context).use { reader ->
                    reader.useEntries { entries ->
                        entries.count { entry ->
                            coroutineContext.ensureActive()
                            entry.isFile && ImageUtil.isImage(entry.name) {
                                reader.getInputStream(entry.name)!!
                            }
                        }
                    }
                }.takeIf { it > 0 }
            }
            if (count != null) chapterPageCounts.put(key, count)
            count
        }
    }

    /** A file that can't be read gives no details; cancelling the read still stops the caller. */
    private inline fun <T> readOrNull(read: () -> T?): T? = try {
        read()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        logcat(LogPriority.WARN, error) { "Couldn't read a downloaded file" }
        null
    }

    suspend fun downloadedThumbnail(file: DownloadedFile): String? =
        withContext(metadataDispatcher) { thumbnails.getOrCreate(file) }

    fun cachedThumbnail(file: DownloadedFile): String? = thumbnails.cached(file)

    fun indexing(anime: Boolean) = if (anime) animeCache.isInitializing else mangaCache.isInitializing

    fun refresh(anime: Boolean) {
        if (anime) {
            animeCache.invalidateCache(notifyOnIndexStart = false)
        } else {
            mangaCache.invalidateCache(notifyOnIndexStart = false)
        }
    }

    suspend fun awaitIndex(anime: Boolean) {
        if (anime) animeCache.awaitIndex() else mangaCache.awaitIndex()
    }

    suspend fun isOnDisk(anime: Boolean, titleId: Long, itemId: Long): Boolean {
        return if (anime) {
            val title = getAnime.await(titleId) ?: return false
            val item = episodes.getEpisodeById(itemId)?.takeIf { it.animeId == titleId } ?: return false
            animeDownloads.isEpisodeDownloaded(
                item.name,
                item.scanlator,
                item.url,
                title.title,
                title.source,
                skipCache = true,
            )
        } else {
            val title = getManga.await(titleId) ?: return false
            val item = chapters.getChapterById(itemId)?.takeIf { it.mangaId == titleId } ?: return false
            val source = mangaSources.getOrStub(title.source)
            mangaDownloads.isChapterDownloadedOnDisk(item.name, item.scanlator, item.url, title.title, source)
        }
    }

    suspend fun castDownloads(selection: Map<Long, List<Long>>): List<DownloadedCastEpisode> {
        return selection.flatMap { (titleId, itemIds) ->
            if (itemIds.isEmpty()) return@flatMap emptyList()
            val anime = getAnime.await(titleId) ?: return@flatMap emptyList()
            val source = animeSources.getOrStub(anime.source)
            val byId = episodes.getEpisodeByAnimeId(titleId).associateBy { it.id }
            itemIds.distinct().mapNotNull { id ->
                val episode = byId[id] ?: return@mapNotNull null
                try {
                    DownloadedCastEpisode(anime, episode, animeDownloads.buildVideo(source, anime, episode))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    logcat(LogPriority.WARN, error) { "Couldn't open downloaded episode: $id" }
                    null
                }
            }
        }
    }

    suspend fun updateFinished(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean {
        return if (anime) {
            val episode = episodes.getEpisodeById(item.id)?.takeIf { it.animeId == titleId } ?: return false
            setSeenStatus.await(!item.finished, episode) !is SetSeenStatus.Result.InternalError
        } else {
            val chapter = chapters.getChapterById(item.id)?.takeIf { it.mangaId == titleId } ?: return false
            setReadStatus.await(!item.finished, chapter) !is SetReadStatus.Result.InternalError
        }
    }

    suspend fun updateBookmark(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean {
        if (anime) {
            val episode = episodes.getEpisodeById(item.id)?.takeIf { it.animeId == titleId } ?: return false
            episodes.updateEpisode(EpisodeUpdate(episode.id, bookmark = !item.bookmarked))
        } else {
            val chapter = chapters.getChapterById(item.id)?.takeIf { it.mangaId == titleId } ?: return false
            chapters.update(ChapterUpdate(chapter.id) { bookmark = !item.bookmarked })
        }
        return true
    }

    suspend fun downloadedSelection(anime: Boolean, titleIds: List<Long>): Map<Long, List<Long>> {
        return titleIds.associateWith { id ->
            if (anime) {
                val title = getAnime.await(id) ?: return@associateWith emptyList()
                // Sources list the newest first: playback goes the other way, like the title screen.
                episodes.getEpisodeByAnimeId(id).sortedByDescending { it.sourceOrder }.filter { episode ->
                    animeDownloads.isEpisodeDownloaded(
                        episode.name,
                        episode.scanlator,
                        episode.url,
                        title.title,
                        title.source,
                        skipCache = true,
                    )
                }.map { it.id }
            } else {
                val title = getManga.await(id) ?: return@associateWith emptyList()
                val source = mangaSources.getOrStub(title.source)
                chapters.getChapterByMangaId(id).filter { chapter ->
                    mangaDownloads.isChapterDownloadedOnDisk(
                        chapter.name,
                        chapter.scanlator,
                        chapter.url,
                        title.title,
                        source,
                    )
                }.map { it.id }
            }
        }
    }

    suspend fun setFinished(anime: Boolean, selection: Map<Long, List<Long>>, finished: Boolean): Boolean {
        val ids = selection.mapValues { (_, items) -> items.toSet() }
        return if (anime) {
            val selected = ids.flatMap { (title, items) ->
                episodes.getEpisodeByAnimeId(title).filter { it.id in items }
            }
            setSeenStatus.await(finished, *selected.toTypedArray()) !is SetSeenStatus.Result.InternalError
        } else {
            val selected = ids.flatMap { (title, items) ->
                chapters.getChapterByMangaId(title).filter { it.id in items }
            }
            setReadStatus.await(finished, *selected.toTypedArray()) !is SetReadStatus.Result.InternalError
        }
    }

    suspend fun setBookmarks(anime: Boolean, titleId: Long, ids: Set<Long>, bookmarked: Boolean) {
        if (anime) {
            val updates = episodes.getEpisodeByAnimeId(titleId).filter { it.id in ids }
                .map { EpisodeUpdate(it.id, bookmark = bookmarked) }
            episodes.updateAllEpisodes(updates)
        } else {
            val updates = chapters.getChapterByMangaId(titleId).filter { it.id in ids }
                .map { ChapterUpdate(it.id) { bookmark = bookmarked } }
            chapters.updateAllChapters(updates)
        }
    }

    fun delete(anime: Boolean, titleId: Long, ids: Set<Long>) {
        viewModelScope.launchIO { deleteSelection(anime, mapOf(titleId to ids)) }
    }

    suspend fun deleteSelection(anime: Boolean, selection: Map<Long, Set<Long>>) {
        for ((titleId, ids) in selection) {
            if (ids.isEmpty()) continue
            if (anime) {
                val title = getAnime.await(titleId) ?: continue
                val items = episodes.getEpisodeByAnimeId(titleId).filter { it.id in ids }
                animeDownloads.deleteEpisodes(items, title, animeSources.getOrStub(title.source))
            } else {
                val title = getManga.await(titleId) ?: continue
                val items = chapters.getChapterByMangaId(titleId).filter { it.id in ids }
                mangaDownloads.deleteChapters(items, title, mangaSources.getOrStub(title.source))
            }
        }
    }
}

internal fun isDownloadVisible(id: Long, secretIds: Set<Long>, parentId: Long? = null): Boolean =
    id !in secretIds && parentId !in secretIds

private fun Anime.downloadedTitle(count: Int, sourceName: String) =
    DownloadedTitle(id, title, source, sourceName, favorite, asAnimeCover(), count, backdrop = this)

private fun Manga.downloadedTitle(count: Int, sourceName: String) =
    DownloadedTitle(id, title, source, sourceName, favorite, asMangaCover(), count)

internal sealed interface DownloadsState<out T> {
    data object Loading : DownloadsState<Nothing>
    data object Failed : DownloadsState<Nothing>
    data class Ready<T>(val data: T) : DownloadsState<T>
}

internal data class DownloadedTitle(
    val id: Long,
    val title: String,
    val sourceId: Long,
    val sourceName: String,
    val inLibrary: Boolean,
    val cover: Any,
    val count: Int,
    val bytes: Long? = null,
    val folderUri: Uri? = null,
    val backdrop: Anime? = null,
    val latestModifiedAt: Long = 0L,
)

internal data class DownloadedTitleDetails(
    val title: DownloadedTitle,
    val items: List<DownloadedItem>,
    val description: String?,
    val genres: List<String>,
)

internal data class DownloadedItem(
    val id: Long,
    val sourceOrder: Long,
    val name: String,
    val scanlator: String?,
    val finished: Boolean,
    val bookmarked: Boolean,
    val position: Long,
    val durationMs: Long? = null,
    val previewUrl: String? = null,
    val number: Double? = null,
    val file: DownloadedFile?,
) {
    val started get() = position > 0
}

private class OpenTitle(val scope: CoroutineScope, val state: StateFlow<DownloadsState<DownloadedTitleDetails?>>)

private const val MAX_OPEN_TITLES = 3

private data class IndexedTitle(val title: DownloadedTitle, val folder: UniFile?)

private class MeasuredFolder(
    private val folder: UniFile,
    private val count: Int,
    val bytes: Long?,
    val latestModifiedAt: Long,
) {
    /** The download cache hands out new folders each time it indexes the disk. */
    fun isCurrent(entry: IndexedTitle) = folder === entry.folder && count == entry.title.count
}

private data class TitleFiles<T>(val entry: T, val title: DownloadedTitle, val files: DownloadedFiles?)

internal data class DownloadCatalog(
    val titles: List<DownloadedTitle>,
    val volume: DownloadVolume?,
    val measuring: Boolean,
)

internal data class DownloadVolume(val path: String, val availableBytes: Long?, val totalBytes: Long?)
