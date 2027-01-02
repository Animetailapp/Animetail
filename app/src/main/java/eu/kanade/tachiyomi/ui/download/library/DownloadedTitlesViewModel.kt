package eu.kanade.tachiyomi.ui.download.library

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
import eu.kanade.tachiyomi.data.download.anime.KeptVideo
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadProvider
import eu.kanade.tachiyomi.ui.download.library.data.DownloadSizeStore
import eu.kanade.tachiyomi.ui.download.library.data.DownloadThumbnails
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedAnime
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedManga
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedMedia
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedVideoMetadata
import eu.kanade.tachiyomi.ui.download.library.data.FolderSize
import eu.kanade.tachiyomi.ui.download.library.data.IndexedTitle
import eu.kanade.tachiyomi.ui.download.library.data.readVideoDuration
import eu.kanade.tachiyomi.ui.download.library.data.readVideoMetadata
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import eu.kanade.tachiyomi.ui.player.cast.DownloadedCastEpisode
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.core.archive.archiveReader
import tachiyomi.core.common.storage.displayablePath
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.i18n.tail.TLMR
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
internal class DownloadedTitlesViewModel(
    animeDb: AnimeDatabaseHandler,
    mangaDb: MangaDatabaseHandler,
    animeCache: AnimeDownloadCache,
    mangaCache: MangaDownloadCache,
    private val animeDownloads: AnimeDownloadManager,
    private val mangaDownloads: MangaDownloadManager,
    animeSources: AnimeSourceManager,
    mangaSources: MangaSourceManager,
    episodes: EpisodeRepository,
    chapters: ChapterRepository,
    getAnime: GetAnime,
    getManga: GetManga,
    animeProvider: AnimeDownloadProvider,
    mangaProvider: MangaDownloadProvider,
    private val storageManager: StorageManager,
    private val context: Context,
    setSeenStatus: SetSeenStatus,
    setReadStatus: SetReadStatus,
) : ViewModel() {

    private val animeMedia = DownloadedAnime(
        animeDb,
        animeCache,
        animeDownloads,
        animeSources,
        episodes,
        getAnime,
        animeProvider,
        setSeenStatus,
    )
    private val mangaMedia = DownloadedManga(
        mangaDb,
        mangaCache,
        mangaDownloads,
        mangaSources,
        chapters,
        getManga,
        mangaProvider,
        setReadStatus,
    )

    val queueSize = combine(animeDownloads.queueState, mangaDownloads.queueState) { anime, manga ->
        anime.size + manga.size
    }

    private val videoDurations = LruCache<Pair<Uri, Long>, Long>(256)
    private val videoMetadataCache = LruCache<Pair<Uri, Long>, DownloadedVideoMetadata>(128)
    private val chapterPageCounts = LruCache<Pair<Uri, Long>, Int>(128)
    private val thumbnails = DownloadThumbnails(context)
    private val metadataDispatcher = Dispatchers.IO.limitedParallelism(2)

    private val reloads = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val sizeStore = DownloadSizeStore(File(context.cacheDir, "download_sizes.json"))
    private val folderSizes by lazy { ConcurrentHashMap(sizeStore.read()) }
    private val verifiedFolders = ConcurrentHashMap<Uri, UniFile>()
    private val animeRecalculations = MutableStateFlow(0)
    private val mangaRecalculations = MutableStateFlow(0)
    private val animeCatalog = animeMedia.catalog(animeRecalculations).asDownloadsState()
    private val mangaCatalog = mangaMedia.catalog(mangaRecalculations).asDownloadsState()
    private val titleDetails = object : LinkedHashMap<Pair<Boolean, Long>, OpenTitle>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Boolean, Long>, OpenTitle>): Boolean {
            if (size <= MAX_OPEN_TITLES) return false
            eldest.value.scope.cancel()
            return true
        }
    }

    private fun media(anime: Boolean): DownloadedMedia = if (anime) animeMedia else mangaMedia

    fun titles(anime: Boolean): StateFlow<DownloadsState<DownloadCatalog>> = if (anime) animeCatalog else mangaCatalog

    fun recalculate(anime: Boolean) {
        val catalog = (titles(anime).value as? DownloadsState.Ready)?.data ?: return
        catalog.titles.forEach { title ->
            title.folderUri?.let {
                folderSizes.remove(it.toString())
                verifiedFolders.remove(it)
            }
        }
        val recalculations = if (anime) animeRecalculations else mangaRecalculations
        recalculations.update { it + 1 }
    }

    private fun isCurrent(folder: UniFile, count: Int): Boolean {
        val size = folderSizes[folder.uri.toString()] ?: return false
        if (size.count != count) return false
        if (size.folderModifiedAt <= 0) return false
        if (verifiedFolders[folder.uri] === folder) return true
        val modifiedAt = folder.lastModified()
        if (modifiedAt <= 0 || modifiedAt != size.folderModifiedAt) return false
        verifiedFolders[folder.uri] = folder
        return true
    }

    /**
     * Each title stays subscribed like the catalog, but only the last [MAX_OPEN_TITLES] opened: every subscription
     * reads its folder again on each change of the downloads.
     */
    fun details(anime: Boolean, id: Long): StateFlow<DownloadsState<DownloadedTitleDetails?>> =
        titleDetails.getOrPut(anime to id) {
            val scope = viewModelScope + SupervisorJob(viewModelScope.coroutineContext.job)
            OpenTitle(scope, media(anime).details(id).asDownloadsState(scope))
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
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun DownloadedMedia.catalog(recalculations: Flow<Int>): Flow<DownloadCatalog> =
        combine(titles().distinctUntilChanged(), recalculations) { entries, _ -> entries }
            .transformLatest { entries ->
                val volume = downloadVolume()
                val folders = entries
                    .mapNotNull { entry -> entry.folder?.let { it to entry } }
                    .distinctBy { (folder, _) -> folder.uri }

                fun snapshot(): DownloadCatalog {
                    val unmeasured = folders.count { (folder, _) -> !folderSizes.containsKey(folder.uri.toString()) }
                    return DownloadCatalog(
                        titles = entries.map(::withMeasuredSize),
                        volume = volume,
                        measuring = unmeasured > 0,
                        measuredCount = folders.size - unmeasured,
                        totalCount = folders.size,
                    )
                }

                emit(snapshot())
                val outdated = folders
                    .filterNot { (folder, entry) ->
                        currentCoroutineContext().ensureActive()
                        isCurrent(folder, entry.title.count)
                    }
                    .sortedBy { (folder, _) -> folderSizes.containsKey(folder.uri.toString()) }
                if (outdated.isEmpty()) return@transformLatest

                var lastEmit = TimeSource.Monotonic.markNow()
                var lastSave = TimeSource.Monotonic.markNow()
                outdated.asFlow()
                    .flatMapMerge(concurrency = MEASURE_PARALLELISM) { (folder, entry) ->
                        flow {
                            val folderModifiedAt = folder.lastModified()
                            val files = readFiles(folder, includeDetails = false)
                            folderSizes[folder.uri.toString()] = FolderSize(
                                count = entry.title.count,
                                folderModifiedAt = folderModifiedAt,
                                bytes = files?.bytes,
                                latestModifiedAt = files?.latestModifiedAt ?: 0L,
                            )
                            if (folderModifiedAt > 0) verifiedFolders[folder.uri] = folder
                            emit(Unit)
                        }
                    }
                    .collect {
                        if (lastEmit.elapsedNow() >= PROGRESS_INTERVAL) {
                            emit(snapshot())
                            lastEmit = TimeSource.Monotonic.markNow()
                        }
                        if (lastSave.elapsedNow() >= SAVE_INTERVAL) {
                            sizeStore.write(HashMap(folderSizes))
                            lastSave = TimeSource.Monotonic.markNow()
                        }
                    }
                sizeStore.write(HashMap(folderSizes))
                emit(snapshot())
            }

    private fun withMeasuredSize(entry: IndexedTitle): DownloadedTitle {
        val uri = entry.folder?.uri ?: return entry.title
        val measured = folderSizes[uri.toString()]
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

    fun indexing(anime: Boolean) = media(anime).indexing

    fun refresh(anime: Boolean) = media(anime).refresh()

    suspend fun awaitIndex(anime: Boolean) = media(anime).awaitIndex()

    suspend fun isOnDisk(anime: Boolean, titleId: Long, itemId: Long): Boolean =
        media(anime).isOnDisk(titleId, itemId)

    suspend fun castDownloads(selection: Map<Long, List<Long>>): List<DownloadedCastEpisode> =
        animeMedia.castDownloads(selection)

    suspend fun updateFinished(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean =
        media(anime).updateFinished(titleId, item)

    suspend fun updateBookmark(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean =
        media(anime).updateBookmark(titleId, item)

    suspend fun downloadedSelection(anime: Boolean, titleIds: List<Long>): Map<Long, List<Long>> =
        media(anime).downloadedSelection(titleIds)

    suspend fun setFinished(anime: Boolean, selection: Map<Long, List<Long>>, finished: Boolean): Boolean =
        media(anime).setFinished(selection, finished)

    suspend fun setBookmarks(anime: Boolean, titleId: Long, ids: Set<Long>, bookmarked: Boolean) =
        media(anime).setBookmarks(titleId, ids, bookmarked)

    fun delete(anime: Boolean, titleId: Long, ids: Set<Long>) {
        viewModelScope.launchIO { deleteSelection(anime, mapOf(titleId to ids)) }
    }

    fun keepVideos(titleId: Long, ids: Set<Long>, keep: KeptVideo) {
        viewModelScope.launchIO {
            if (!animeMedia.keepVideos(titleId, ids, keep)) {
                withUIContext { context.toast(TLMR.strings.downloads_keep_video_failed) }
            }
        }
    }

    suspend fun deleteSelection(anime: Boolean, selection: Map<Long, Set<Long>>) =
        media(anime).deleteSelection(selection)
}

private class OpenTitle(val scope: CoroutineScope, val state: StateFlow<DownloadsState<DownloadedTitleDetails?>>)

private const val MAX_OPEN_TITLES = 3
private const val MEASURE_PARALLELISM = 4
private val PROGRESS_INTERVAL = 500.milliseconds
private val SAVE_INTERVAL = 5.seconds
