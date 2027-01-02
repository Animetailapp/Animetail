package com.animetail.desktop.download

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.DataSaverMode
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.DownloadQueueEntity
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.ReaderPageData
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.network.DataSaverKind
import com.animetail.desktop.network.DataSaverService
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.CompressionMethod
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    ERROR,
}

data class DownloadTask(
    val id: String,
    val mediaType: MediaType,
    val entryId: Long,
    val itemId: Long,
    val entryTitle: String,
    val itemName: String,
    val sourceId: Long,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val orderIndex: Int = 0,
)

data class DownloadedTitleSummary(
    val entry: MediaEntry,
    val downloadedCount: Int,
    val totalSizeBytes: Long,
)

fun sanitizeFileName(raw: String, disallowNonAscii: Boolean = false): String {
    val normalized = if (disallowNonAscii) {
        java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            .replace(Regex("[^\\x20-\\x7E]"), "")
    } else {
        raw
    }
    val cleaned = normalized
        .replace(INVALID_FILENAME_CHARS, "")
        .replace(WHITESPACE_RUN, " ")
        .trim()
        .trimEnd('.', ' ')
    val base = if (cleaned.isEmpty()) "untitled" else cleaned
    val truncated = if (base.length > MAX_FILENAME_LENGTH) {
        base.substring(0, MAX_FILENAME_LENGTH).trimEnd('.', ' ')
    } else {
        base
    }
    if (truncated.isEmpty()) return "untitled"
    val upperName = truncated.substringBefore('.').uppercase(Locale.ROOT)
    return if (upperName in WINDOWS_RESERVED_NAMES) "_$truncated" else truncated
}

fun shortUrlHash(url: String): String {
    val digest = java.security.MessageDigest.getInstance("SHA-1").digest(url.toByteArray(Charsets.UTF_8))
    return digest.take(4).joinToString("") { "%02x".format(it) }
}

class DownloadManager(
    private val scope: CoroutineScope,
    private val paths: AppPaths,
    private val settingsStore: SettingsStore,
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore,
    private val extensionManager: ExtensionManager,
    private val client: OkHttpClient,
) {
    private val dataSaverService = DataSaverService(client)
    private val stateLock = Any()

    private val tasks = mutableListOf<DownloadTask>()
    private val itemUrls = mutableMapOf<String, String>()
    private val activeJobs = mutableMapOf<String, Job>()
    private var nextOrderIndex = 0
    private var isShutDown = false

    @Volatile
    private var currentSemaphoreSlots = settingsStore.current.downloadParallelSlots.coerceIn(1, 5)

    @Volatile
    private var downloadSemaphore = Semaphore(currentSemaphoreSlots)

    private val _queue = MutableStateFlow<List<DownloadTask>>(emptyList())
    val queue: StateFlow<List<DownloadTask>> = _queue.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _activeCount = MutableStateFlow(0)
    val activeCount: StateFlow<Int> = _activeCount.asStateFlow()

    @Volatile
    private var cachedFfmpegPath: String? = null

    @Volatile
    private var ffmpegChecked = false

    init {
        restoreQueueFromDb()
        dispatchPending()
    }

    fun downloadRootDir(): File {
        val custom = settingsStore.current.downloadDir.trim()
        return if (custom.isNotEmpty()) File(custom) else File(paths.rootDir, "downloads")
    }

    fun enqueueEpisodes(entry: MediaEntry, episodes: List<EpisodeItem>) {
        if (episodes.isEmpty()) return
        val newEntities = mutableListOf<DownloadQueueEntity>()
        synchronized(stateLock) {
            if (isShutDown) return
            episodes.forEach { ep ->
                val taskId = buildTaskId(MediaType.ANIME, entry.id, ep.id)
                if (tasks.any { it.id == taskId && it.status != DownloadStatus.COMPLETED }) return@forEach
                if (isEpisodeDownloaded(entry, ep)) return@forEach
                tasks.removeAll { it.id == taskId && it.status == DownloadStatus.COMPLETED }

                val status = if (_isPaused.value) DownloadStatus.PAUSED else DownloadStatus.QUEUED
                val task = DownloadTask(
                    id = taskId,
                    mediaType = MediaType.ANIME,
                    entryId = entry.id,
                    itemId = ep.id,
                    entryTitle = entry.effectiveTitle,
                    itemName = ep.name,
                    sourceId = entry.sourceId,
                    status = status,
                    orderIndex = nextOrderIndex++,
                )
                tasks.add(task)
                itemUrls[taskId] = ep.url
                newEntities.add(task.toEntity(ep.url))
            }
            publishStateLocked()
        }
        newEntities.forEach { extrasStore.upsertDownloadQueueItem(it) }
        if (!_isPaused.value) dispatchPending()
    }

    fun enqueueChapters(entry: MediaEntry, chapters: List<ChapterItem>) {
        if (chapters.isEmpty()) return
        val newEntities = mutableListOf<DownloadQueueEntity>()
        synchronized(stateLock) {
            if (isShutDown) return
            chapters.forEach { ch ->
                val taskId = buildTaskId(MediaType.MANGA, entry.id, ch.id)
                if (tasks.any { it.id == taskId && it.status != DownloadStatus.COMPLETED }) return@forEach
                if (isChapterDownloaded(entry, ch)) return@forEach
                tasks.removeAll { it.id == taskId && it.status == DownloadStatus.COMPLETED }

                val status = if (_isPaused.value) DownloadStatus.PAUSED else DownloadStatus.QUEUED
                val task = DownloadTask(
                    id = taskId,
                    mediaType = MediaType.MANGA,
                    entryId = entry.id,
                    itemId = ch.id,
                    entryTitle = entry.effectiveTitle,
                    itemName = ch.name,
                    sourceId = entry.sourceId,
                    status = status,
                    orderIndex = nextOrderIndex++,
                )
                tasks.add(task)
                itemUrls[taskId] = ch.url
                newEntities.add(task.toEntity(ch.url))
            }
            publishStateLocked()
        }
        newEntities.forEach { extrasStore.upsertDownloadQueueItem(it) }
        if (!_isPaused.value) dispatchPending()
    }

    fun pause() {
        val jobsToCancel: List<Job>
        val pausedEntities = mutableListOf<DownloadQueueEntity>()
        synchronized(stateLock) {
            _isPaused.value = true
            jobsToCancel = activeJobs.values.toList()
            activeJobs.clear()
            for (i in tasks.indices) {
                val task = tasks[i]
                if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
                    val updated = task.copy(status = DownloadStatus.PAUSED)
                    tasks[i] = updated
                    pausedEntities.add(updated.toEntity(itemUrls[task.id].orEmpty()))
                }
            }
            publishStateLocked()
        }
        jobsToCancel.forEach { it.cancel() }
        pausedEntities.forEach { extrasStore.upsertDownloadQueueItem(it) }
    }

    fun resume() {
        val resumedEntities = mutableListOf<DownloadQueueEntity>()
        synchronized(stateLock) {
            _isPaused.value = false
            for (i in tasks.indices) {
                val task = tasks[i]
                if (task.status == DownloadStatus.PAUSED) {
                    val updated = task.copy(status = DownloadStatus.QUEUED, errorMessage = null)
                    tasks[i] = updated
                    resumedEntities.add(updated.toEntity(itemUrls[task.id].orEmpty()))
                }
            }
            publishStateLocked()
        }
        resumedEntities.forEach { extrasStore.upsertDownloadQueueItem(it) }
        dispatchPending()
    }

    fun cancelTask(taskId: String) {
        val jobToCancel: Job?
        val removedTask: DownloadTask?
        synchronized(stateLock) {
            jobToCancel = activeJobs.remove(taskId)
            val idx = tasks.indexOfFirst { it.id == taskId }
            removedTask = if (idx >= 0) tasks.removeAt(idx) else null
            itemUrls.remove(taskId)
            publishStateLocked()
        }
        jobToCancel?.cancel()
        extrasStore.deleteDownloadQueueItem(taskId)
        if (removedTask != null && removedTask.status != DownloadStatus.COMPLETED) {
            cleanupTaskTempFiles(removedTask)
        }
        dispatchPending()
    }

    fun moveToTop(taskId: String) {
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val target = tasks[idx]
            if (target.status == DownloadStatus.COMPLETED) return
            val minOrder = tasks
                .filter { it.status != DownloadStatus.COMPLETED }
                .minOfOrNull { it.orderIndex } ?: 0
            tasks[idx] = target.copy(orderIndex = minOrder - 1)
            tasks.sortBy { it.orderIndex }
            tasks.forEachIndexed { index, task ->
                tasks[index] = task.copy(orderIndex = index)
            }
            nextOrderIndex = tasks.size
            publishStateLocked()
        }
        dispatchPending()
    }

    fun retryTask(taskId: String) {
        val updatedEntity: DownloadQueueEntity?
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val task = tasks[idx]
            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.COMPLETED) return
            val nextStatus = if (_isPaused.value) DownloadStatus.PAUSED else DownloadStatus.QUEUED
            val updated = task.copy(
                status = nextStatus,
                errorMessage = null,
            )
            tasks[idx] = updated
            updatedEntity = updated.toEntity(itemUrls[task.id].orEmpty())
            publishStateLocked()
        }
        updatedEntity?.let { extrasStore.upsertDownloadQueueItem(it) }
        if (!_isPaused.value) dispatchPending()
    }

    fun clearQueue() {
        val jobsToCancel: List<Job>
        val toClean: List<DownloadTask>
        synchronized(stateLock) {
            jobsToCancel = activeJobs.values.toList()
            activeJobs.clear()
            toClean = tasks.filter { it.status != DownloadStatus.COMPLETED }
            tasks.clear()
            itemUrls.clear()
            nextOrderIndex = 0
            publishStateLocked()
        }
        jobsToCancel.forEach { it.cancel() }
        toClean.forEach { cleanupTaskTempFiles(it) }
        extrasStore.clearDownloadQueue()
    }

    fun getDownloadedEpisodeFile(entry: MediaEntry, episode: EpisodeItem): File? {
        val dir = entryDownloadDir(entry)
        if (!dir.isDirectory) return null
        val safeName = sanitizeFileName(episode.name)
        return VIDEO_EXTENSIONS.firstNotNullOfOrNull { ext ->
            val candidate = File(dir, "$safeName.$ext")
            candidate.takeIf { it.isFile && it.length() > 0L }
        }
    }

    fun getDownloadedChapterPath(entry: MediaEntry, chapter: ChapterItem): File? {
        val dir = entryDownloadDir(entry)
        if (!dir.isDirectory) return null
        val safeName = sanitizeFileName(chapter.name)
        val cbz = File(dir, "$safeName.cbz")
        if (cbz.isFile && cbz.length() > 0L) return cbz
        val folder = File(dir, safeName)
        if (folder.isDirectory && hasImageFiles(folder)) return folder
        return null
    }

    fun isEpisodeDownloaded(entry: MediaEntry, episode: EpisodeItem): Boolean =
        getDownloadedEpisodeFile(entry, episode) != null

    fun isChapterDownloaded(entry: MediaEntry, chapter: ChapterItem): Boolean =
        getDownloadedChapterPath(entry, chapter) != null

    fun deleteEpisodeDownload(entry: MediaEntry, episode: EpisodeItem): Boolean {
        val dir = entryDownloadDir(entry)
        if (!dir.isDirectory) return false
        val safeName = sanitizeFileName(episode.name)
        var deleted = false
        VIDEO_EXTENSIONS.forEach { ext ->
            val file = File(dir, "$safeName.$ext")
            if (file.isFile && file.delete()) deleted = true
            val part = File(dir, "$safeName.$ext.part")
            if (part.isFile && part.delete()) deleted = true
        }
        val tmpPart = File(dir, "$safeName.part")
        if (tmpPart.isFile && tmpPart.delete()) deleted = true
        pruneEmptyDirs(dir, File(downloadRootDir(), "anime"))
        return deleted
    }

    fun deleteChapterDownload(entry: MediaEntry, chapter: ChapterItem): Boolean {
        val dir = entryDownloadDir(entry)
        if (!dir.isDirectory) return false
        val safeName = sanitizeFileName(chapter.name)
        var deleted = false
        val cbz = File(dir, "$safeName.cbz")
        if (cbz.isFile && cbz.delete()) deleted = true
        val cbzTmp = File(dir, "$safeName.cbz.tmp")
        if (cbzTmp.isFile && cbzTmp.delete()) deleted = true
        val folder = File(dir, safeName)
        if (folder.isDirectory && folder.deleteRecursively()) deleted = true
        pruneEmptyDirs(dir, File(downloadRootDir(), "manga"))
        return deleted
    }

    fun deleteAllDownloadsForEntry(entry: MediaEntry): Long {
        val dir = entryDownloadDir(entry)
        if (!dir.exists()) return 0L
        val freed = computeDirSize(dir)
        dir.deleteRecursively()
        val stopRoot = File(downloadRootDir(), if (entry.mediaType == MediaType.ANIME) "anime" else "manga")
        dir.parentFile?.let { pruneEmptyDirs(it, stopRoot) }
        return freed
    }

    fun getDownloadedTitles(): List<DownloadedTitleSummary> {
        val entries = sqlDelight.getAllEntries(extrasStore = extrasStore)
        val summaries = mutableListOf<DownloadedTitleSummary>()
        entries.forEach { entry ->
            val dir = entryDownloadDir(entry)
            if (!dir.isDirectory) return@forEach
            val children = dir.listFiles().orEmpty()
            var count = 0
            var size = 0L
            if (entry.mediaType == MediaType.ANIME) {
                children.forEach { file ->
                    val ext = file.extension.lowercase(Locale.ROOT)
                    if (file.isFile && ext in VIDEO_EXTENSIONS && file.length() > 0L) {
                        count++
                        size += file.length()
                    }
                }
            } else {
                children.forEach { child ->
                    when {
                        child.isFile && child.extension.equals("cbz", ignoreCase = true) && child.length() > 0L -> {
                            count++
                            size += child.length()
                        }

                        child.isDirectory && hasImageFiles(child) -> {
                            count++
                            size += computeDirSize(child)
                        }
                    }
                }
            }
            if (count > 0) {
                summaries.add(
                    DownloadedTitleSummary(
                        entry = entry,
                        downloadedCount = count,
                        totalSizeBytes = size,
                    ),
                )
            }
        }
        return summaries.sortedBy { it.entry.effectiveTitle.lowercase(Locale.ROOT) }
    }

    fun totalDownloadStorageBytes(): Long = computeDirSize(downloadRootDir())

    fun invalidateDownloadCache() {
        sqlDelight.triggerRefresh()
    }

    fun shouldAutoDeleteAfterConsume(entry: MediaEntry, isBookmarked: Boolean): Boolean {
        val s = settingsStore.current
        if (isBookmarked && !s.removeBookmarkedChapters) return false
        val excluded = if (entry.mediaType == MediaType.ANIME) {
            s.removeExcludeAnimeCategories
        } else {
            s.removeExcludeMangaCategories
        }
        if (excluded.isNotEmpty() && entry.categoryIds.any { it in excluded }) return false
        return true
    }

    internal fun effectiveItemName(rawName: String, url: String): String {
        val s = settingsStore.current
        val base = sanitizeFileName(rawName, disallowNonAscii = s.disallowNonAsciiFilenames)
        return if (s.includeDownloadFilenameHash || s.enableChapterNameHash) {
            "${base}_${shortUrlHash(url)}"
        } else {
            base
        }
    }

    fun shutdown() {
        val jobsToCancel: List<Job>
        val toReset = mutableListOf<DownloadQueueEntity>()
        synchronized(stateLock) {
            isShutDown = true
            jobsToCancel = activeJobs.values.toList()
            activeJobs.clear()
            for (i in tasks.indices) {
                val task = tasks[i]
                if (task.status == DownloadStatus.DOWNLOADING) {
                    val reset = task.copy(status = DownloadStatus.QUEUED)
                    tasks[i] = reset
                    toReset.add(reset.toEntity(itemUrls[task.id].orEmpty()))
                }
            }
            publishStateLocked()
        }
        jobsToCancel.forEach { it.cancel() }
        toReset.forEach { extrasStore.upsertDownloadQueueItem(it) }
    }

    private fun restoreQueueFromDb() {
        val stored = extrasStore.getDownloadQueue()
        synchronized(stateLock) {
            tasks.clear()
            itemUrls.clear()
            nextOrderIndex = 0
            stored.forEach { entity ->
                val rawStatus = runCatching { DownloadStatus.valueOf(entity.status) }
                    .getOrDefault(DownloadStatus.QUEUED)
                if (rawStatus == DownloadStatus.COMPLETED) return@forEach
                val restoredStatus = if (rawStatus == DownloadStatus.DOWNLOADING) {
                    DownloadStatus.QUEUED
                } else {
                    rawStatus
                }
                val progress = if (entity.total > 0) {
                    (entity.progress.toFloat() / entity.total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val task = DownloadTask(
                    id = entity.id,
                    mediaType = entity.mediaType,
                    entryId = entity.entryId,
                    itemId = entity.itemId,
                    entryTitle = entity.entryTitle,
                    itemName = entity.itemName,
                    sourceId = entity.sourceId,
                    status = restoredStatus,
                    progress = progress,
                    bytesDownloaded = entity.progress.toLong().coerceAtLeast(0L),
                    totalBytes = entity.total.toLong().coerceAtLeast(0L),
                    errorMessage = entity.error,
                    orderIndex = nextOrderIndex++,
                )
                tasks.add(task)
                itemUrls[entity.id] = entity.itemUrl
                if (rawStatus == DownloadStatus.DOWNLOADING) {
                    extrasStore.upsertDownloadQueueItem(entity.copy(status = DownloadStatus.QUEUED.name))
                }
            }
            publishStateLocked()
        }
    }

    private fun dispatchPending() {
        val maxSlots = settingsStore.current.downloadParallelSlots.coerceIn(1, 5)
        val toLaunch = mutableListOf<DownloadTask>()
        val semaphore: Semaphore
        synchronized(stateLock) {
            if (isShutDown || _isPaused.value) return
            if (activeJobs.isEmpty() && currentSemaphoreSlots != maxSlots) {
                currentSemaphoreSlots = maxSlots
                downloadSemaphore = Semaphore(maxSlots)
            }
            semaphore = downloadSemaphore
            val available = (maxSlots - activeJobs.size).coerceAtLeast(0)
            if (available == 0) return
            val candidates = tasks
                .filter { it.status == DownloadStatus.QUEUED && it.id !in activeJobs }
                .sortedBy { it.orderIndex }
                .let { list ->
                    if (settingsStore.current.parallelDownloadsAnySource) {
                        list
                    } else {
                        val activeSources = tasks.filter { it.id in activeJobs }.mapTo(hashSetOf()) { it.sourceId }
                        val picked = mutableListOf<DownloadTask>()
                        for (t in list) {
                            if (t.sourceId !in activeSources) {
                                picked.add(t)
                                activeSources.add(t.sourceId)
                            }
                        }
                        picked
                    }
                }
                .take(available)
            candidates.forEach { task ->
                val idx = tasks.indexOfFirst { it.id == task.id }
                if (idx >= 0) {
                    val running = task.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null)
                    tasks[idx] = running
                    toLaunch.add(running)
                }
            }
            if (toLaunch.isNotEmpty()) {
                publishStateLocked()
            }
        }
        toLaunch.forEach { task ->
            val job = scope.launch(Dispatchers.IO) {
                runTaskWithSemaphore(task, semaphore)
            }
            synchronized(stateLock) {
                activeJobs[task.id] = job
                publishStateLocked()
            }
        }
    }

    private suspend fun runTaskWithSemaphore(task: DownloadTask, semaphore: Semaphore) {
        try {
            semaphore.withPermit {
                extrasStore.upsertDownloadQueueItem(task.toEntity(getItemUrl(task.id)))
                val resultPath = try {
                    when (task.mediaType) {
                        MediaType.MANGA -> downloadMangaChapter(task)
                        MediaType.ANIME -> downloadAnimeEpisode(task)
                    }
                } catch (e: IOException) {
                    val msg = e.message.orEmpty()
                    val expired = msg.contains("403") || msg.contains("410") || msg.contains("404")
                    if (settingsStore.current.downloadRetryFreshLink && expired) {
                        when (task.mediaType) {
                            MediaType.MANGA -> downloadMangaChapter(task)
                            MediaType.ANIME -> downloadAnimeEpisode(task)
                        }
                    } else {
                        throw e
                    }
                }
                markTaskCompleted(task.id, resultPath)
            }
        } catch (e: CancellationException) {
            handleTaskCancellation(task.id)
            throw e
        } catch (e: Exception) {
            markTaskError(
                task.id,
                e.message ?: e::class.simpleName ?: LocaleManager.trOrDefault("desktop_err_download", "Download error"),
            )
        } finally {
            synchronized(stateLock) {
                activeJobs.remove(task.id)
                publishStateLocked()
            }
            dispatchPending()
        }
    }

    private suspend fun downloadMangaChapter(task: DownloadTask): File = withContext(Dispatchers.IO) {
        val entry = sqlDelight.getEntryById(task.entryId, MediaType.MANGA, extrasStore)
            ?: throw IOException(
                LocaleManager.trOrDefault("desktop_err_entry_not_found", "Entry not found (id=%d)", task.entryId),
            )
        val chapter = sqlDelight.getChapterItems(entry.id).firstOrNull { it.id == task.itemId }
            ?: throw IOException(
                LocaleManager.trOrDefault("desktop_err_item_not_found", "Chapter not found (id=%d)", task.itemId),
            )

        val pages = extensionManager.fetchReaderPages(entry, chapter)
        if (pages.isEmpty()) {
            throw IOException(
                LocaleManager.trOrDefault("desktop_err_no_pages", "Chapter returned no pages to download."),
            )
        }

        val settings = settingsStore.current
        val targetDir = entryDownloadDir(entry)
        targetDir.mkdirs()
        val safeChapter = sanitizeFileName(chapter.name)
        val stagingDir = File(tmpRootDir(), task.id)
        if (stagingDir.exists()) stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        try {
            val totalPages = pages.size
            val padWidth = if (totalPages >= 1000) 4 else 3
            val completedPages = AtomicInteger(0)
            val downloadedBytes = AtomicLong(0L)
            val pageSemaphore = Semaphore(PAGE_CONCURRENCY)
            val dataSaverKind = if (settings.dataSaverDownloader) {
                settings.dataSaverMode.toDataSaverKind()
            } else {
                DataSaverKind.NONE
            }

            coroutineScope {
                pages.mapIndexed { idx, page ->
                    async {
                        pageSemaphore.withPermit {
                            currentCoroutineContext().ensureActive()
                            val pageNumber = (idx + 1).toString().padStart(padWidth, '0')
                            val writtenBytes = saveReaderPage(
                                page = page,
                                stagingDir = stagingDir,
                                baseName = pageNumber,
                                dataSaverKind = dataSaverKind,
                                dataSaverServerUrl = settings.dataSaverServerUrl,
                                dataSaverQuality = settings.dataSaverQuality,
                                dataSaverGrayscale = settings.dataSaverGrayscale,
                            )
                            val done = completedPages.incrementAndGet()
                            val bytes = downloadedBytes.addAndGet(writtenBytes)
                            val avgSize = if (done > 0) bytes / done else 0L
                            val estTotal = avgSize * totalPages
                            updateTaskProgress(
                                taskId = task.id,
                                progress = done.toFloat() / totalPages.toFloat(),
                                bytesDownloaded = bytes,
                                totalBytes = estTotal,
                                persist = done == totalPages || done % 5 == 0,
                            )
                        }
                    }
                }.awaitAll()
            }

            currentCoroutineContext().ensureActive()
            val comicInfoFile = File(stagingDir, "ComicInfo.xml")
            comicInfoFile.writeText(buildComicInfoXml(entry, chapter, totalPages), Charsets.UTF_8)

            val output: File
            if (settings.saveChaptersAsCbz) {
                val finalCbz = File(targetDir, "$safeChapter.cbz")
                val tempCbz = File(targetDir, "$safeChapter.cbz.tmp")
                if (tempCbz.exists()) tempCbz.delete()

                val stagedFiles = stagingDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
                ZipFile(tempCbz).use { zip ->
                    val imageFiles = stagedFiles.filterNot { it.name.equals("ComicInfo.xml", ignoreCase = true) }
                    if (imageFiles.isNotEmpty()) {
                        val storeParams = ZipParameters().apply {
                            compressionMethod = CompressionMethod.STORE
                        }
                        zip.addFiles(imageFiles, storeParams)
                    }
                    if (comicInfoFile.isFile) {
                        val deflateParams = ZipParameters().apply {
                            compressionMethod = CompressionMethod.DEFLATE
                        }
                        zip.addFile(comicInfoFile, deflateParams)
                    }
                }
                if (finalCbz.exists()) finalCbz.delete()
                if (!tempCbz.renameTo(finalCbz)) {
                    tempCbz.copyTo(finalCbz, overwrite = true)
                    tempCbz.delete()
                }
                val oldFolder = File(targetDir, safeChapter)
                if (oldFolder.isDirectory) oldFolder.deleteRecursively()
                output = finalCbz
            } else {
                val finalFolder = File(targetDir, safeChapter)
                if (finalFolder.exists()) finalFolder.deleteRecursively()
                if (!stagingDir.renameTo(finalFolder)) {
                    stagingDir.copyRecursively(finalFolder, overwrite = true)
                }
                val oldCbz = File(targetDir, "$safeChapter.cbz")
                if (oldCbz.isFile) oldCbz.delete()
                output = finalFolder
            }
            val finalSize = computeDirSize(output)
            updateTaskProgress(
                taskId = task.id,
                progress = 1f,
                bytesDownloaded = finalSize,
                totalBytes = finalSize,
                persist = true,
            )
            output
        } finally {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
        }
    }

    private suspend fun saveReaderPage(
        page: ReaderPageData,
        stagingDir: File,
        baseName: String,
        dataSaverKind: DataSaverKind,
        dataSaverServerUrl: String,
        dataSaverQuality: Int,
        dataSaverGrayscale: Boolean,
    ): Long {
        return when (page) {
            is ReaderPageData.LocalFile -> {
                if (!page.file.isFile) {
                    throw IOException(
                        LocaleManager.trOrDefault(
                            "desktop_err_item_not_found",
                            "Page file not found: %s",
                            page.file.absolutePath,
                        ),
                    )
                }
                val ext = page.file.extension.lowercase(Locale.ROOT).ifBlank { "jpg" }
                val dest = File(stagingDir, "$baseName.$ext")
                page.file.copyTo(dest, overwrite = true)
                dest.length()
            }

            is ReaderPageData.LocalZip -> {
                val ext = page.entryName.substringAfterLast('.', "jpg").lowercase(Locale.ROOT)
                val dest = File(stagingDir, "$baseName.$ext")
                val bytes = com.animetail.desktop.extensions.LocalSources.readLocalArchiveEntryBytes(
                    page.zipFile,
                    page.entryName,
                ) ?: throw IOException(
                    LocaleManager.trOrDefault(
                        "desktop_err_item_not_found",
                        "Archive entry not found: %s",
                        page.entryName,
                    ),
                )
                dest.writeBytes(bytes)
                dest.length()
            }

            is ReaderPageData.Remote -> {
                val lowerUrl = page.imageUrl.substringBefore('?').lowercase(Locale.ROOT)
                val skipDataSaver =
                    (
                        settingsStore.current.dataSaverIgnoreJpeg &&
                            (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg"))
                        ) ||
                        (settingsStore.current.dataSaverIgnoreGif && lowerUrl.endsWith(".gif"))
                val effectiveUrl = if (dataSaverKind != DataSaverKind.NONE && !skipDataSaver) {
                    val base = dataSaverService.transformUrl(
                        originalUrl = page.imageUrl,
                        mode = dataSaverKind,
                        serverUrl = dataSaverServerUrl,
                        quality = dataSaverQuality,
                        grayscale = dataSaverGrayscale,
                    )
                    if (settingsStore.current.dataSaverImageFormat && base.contains("wsrv.nl")) {
                        base.replace("output=webp", "output=jpg")
                    } else {
                        base
                    }
                } else {
                    page.imageUrl
                }
                downloadImageWithFallback(effectiveUrl, page.imageUrl, page.headers, stagingDir, baseName)
            }
        }
    }

    private suspend fun downloadImageWithFallback(
        primaryUrl: String,
        fallbackUrl: String,
        headers: Map<String, String>,
        stagingDir: File,
        baseName: String,
    ): Long {
        val urlsToTry = if (primaryUrl != fallbackUrl) listOf(primaryUrl, fallbackUrl) else listOf(primaryUrl)
        var lastError: Exception? = null
        for (url in urlsToTry) {
            try {
                val requestBuilder = Request.Builder().url(url).get()
                headers.forEach { (key, value) -> requestBuilder.header(key, value) }
                executeCall(requestBuilder.build()).use { response ->
                    if (!response.isSuccessful) {
                        throw IOException(
                            LocaleManager.trOrDefault("desktop_err_http", "HTTP %d downloading page", response.code),
                        )
                    }
                    val contentType = response.header("Content-Type")
                    val bytes = response.body.bytes()
                    if (bytes.isEmpty()) {
                        throw IOException(
                            LocaleManager.trOrDefault("desktop_err_empty_image", "Empty image received"),
                        )
                    }
                    val ext = detectImageExtension(url, contentType, bytes)
                    val dest = File(stagingDir, "$baseName.$ext")
                    dest.writeBytes(bytes)
                    return bytes.size.toLong()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException(
            LocaleManager.trOrDefault("desktop_err_download", "Could not download page %s", baseName),
        )
    }

    private suspend fun downloadAnimeEpisode(task: DownloadTask): File = withContext(Dispatchers.IO) {
        val entry = sqlDelight.getEntryById(task.entryId, MediaType.ANIME, extrasStore)
            ?: throw IOException(
                LocaleManager.trOrDefault("desktop_err_entry_not_found", "Anime entry not found (id=%d)", task.entryId),
            )
        val episode = sqlDelight.getEpisodeItems(entry.id).firstOrNull { it.id == task.itemId }
            ?: throw IOException(
                LocaleManager.trOrDefault("desktop_err_item_not_found", "Episode not found (id=%d)", task.itemId),
            )

        val videos = extensionManager.fetchVideos(entry, episode)
        val video = pickPreferredVideo(videos)
            ?: throw IOException(
                LocaleManager.trOrDefault("desktop_err_no_videos", "No video servers found for %s", episode.name),
            )

        val videoUrl = video.videoUrl.trim()
        val settings = settingsStore.current
        if (settings.useExternalDownloader && settings.externalDownloaderCmd.isNotBlank() &&
            (videoUrl.startsWith("http://", ignoreCase = true) || videoUrl.startsWith("https://", ignoreCase = true))
        ) {
            val targetDir = entryDownloadDir(entry)
            targetDir.mkdirs()
            val safeEp = effectiveItemName(episode.name, episode.url)
            val outPath = File(targetDir, "$safeEp.mp4").absolutePath
            val cmdLine = settings.externalDownloaderCmd
                .replace("{url}", videoUrl)
                .replace("{output}", outPath)
            val parts = cmdLine.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                val exit = ProcessBuilder(parts).redirectErrorStream(true).start().waitFor()
                val outFile = File(outPath)
                if (exit == 0 && outFile.isFile && outFile.length() > 0L) {
                    updateTaskProgress(task.id, 1f, outFile.length(), outFile.length(), persist = true)
                    return@withContext outFile
                }
            }
        }
        if (!videoUrl.startsWith("http://", ignoreCase = true) &&
            !videoUrl.startsWith("https://", ignoreCase = true)
        ) {
            val localFile = File(videoUrl)
            val size = if (localFile.isFile) localFile.length() else 0L
            updateTaskProgress(task.id, 1f, size, size, persist = true)
            return@withContext localFile
        }

        val targetDir = entryDownloadDir(entry)
        targetDir.mkdirs()
        val safeEpisode = sanitizeFileName(episode.name)

        if (isLikelyHlsUrl(videoUrl)) {
            return@withContext downloadHlsVideo(task, video, videoUrl, targetDir, safeEpisode)
        }

        downloadProgressiveOrHls(task, video, videoUrl, targetDir, safeEpisode)
    }

    private suspend fun downloadProgressiveOrHls(
        task: DownloadTask,
        video: Video,
        videoUrl: String,
        targetDir: File,
        safeEpisode: String,
    ): File {
        var retriedAfter416 = false
        while (true) {
            val guessedExt = extractVideoExtension(videoUrl, null)
            var partFile = File(targetDir, "$safeEpisode.$guessedExt.part")
            val existingPart = VIDEO_EXTENSIONS.firstNotNullOfOrNull { ext ->
                File(targetDir, "$safeEpisode.$ext.part").takeIf { it.isFile && it.length() > 0L }
            }
            if (existingPart != null) partFile = existingPart
            val existingBytes = if (partFile.isFile) partFile.length() else 0L

            val requestBuilder = Request.Builder().url(videoUrl).get()
            video.headers?.forEach { (key, value) -> requestBuilder.header(key, value) }
            if (existingBytes > 0L) {
                requestBuilder.header("Range", "bytes=$existingBytes-")
            }

            executeCall(requestBuilder.build()).use { response ->
                if (response.code == 416) {
                    val contentRange = response.header("Content-Range").orEmpty()
                    val remoteTotal = contentRange.substringAfter('/', "").toLongOrNull()
                    if (remoteTotal != null && remoteTotal == existingBytes && existingBytes > 0L) {
                        val finalExt = partFile.name.removeSuffix(".part").substringAfterLast('.', guessedExt)
                        val finalFile = File(targetDir, "$safeEpisode.$finalExt")
                        return finalizePartFile(partFile, finalFile, task.id)
                    }
                    partFile.delete()
                    if (!retriedAfter416) {
                        retriedAfter416 = true
                        return@use
                    }
                    throw IOException(
                        LocaleManager.trOrDefault("desktop_err_http", "HTTP 416 Range Not Satisfiable"),
                    )
                }

                if (!response.isSuccessful) {
                    throw IOException(
                        LocaleManager.trOrDefault("desktop_err_http", "HTTP %d downloading video", response.code),
                    )
                }

                val contentType = response.header("Content-Type").orEmpty()
                if (existingBytes == 0L && contentType.contains("mpegurl", ignoreCase = true)) {
                    val playlistText = response.body.string()
                    return downloadHlsFromText(task, video, videoUrl, playlistText, targetDir, safeEpisode)
                }

                val body = response.body
                val source = body.source()
                if (existingBytes == 0L && source.request(7)) {
                    val prefix = source.buffer.clone().readByteArray(minOf(7L, source.buffer.size))
                        .toString(Charsets.UTF_8)
                    if (prefix.startsWith("#EXTM3U")) {
                        val playlistText = body.string()
                        return downloadHlsFromText(task, video, videoUrl, playlistText, targetDir, safeEpisode)
                    }
                }

                val resolvedExt = if (existingBytes == 0L) {
                    extractVideoExtension(videoUrl, contentType)
                } else {
                    partFile.name.removeSuffix(".part").substringAfterLast('.', guessedExt)
                }
                if (resolvedExt != guessedExt && existingBytes == 0L) {
                    partFile = File(targetDir, "$safeEpisode.$resolvedExt.part")
                }

                val isResumed = response.code == 206 && existingBytes > 0L
                val startOffset = if (isResumed) existingBytes else 0L
                val totalBytes = resolveTotalBytes(response, startOffset, body.contentLength())

                val finalFile = File(targetDir, "$safeEpisode.$resolvedExt")
                var bytesWritten = startOffset
                var lastEmitTime = System.currentTimeMillis()
                var lastEmitBytes = bytesWritten

                body.byteStream().use { input ->
                    FileOutputStream(partFile, isResumed).use { output ->
                        val buffer = ByteArray(IO_BUFFER_SIZE)
                        val startWallMs = System.currentTimeMillis()
                        var bytesThisRun = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            bytesWritten += read
                            bytesThisRun += read
                            val limitKbps = settingsStore.current.downloadSpeedLimitKbps
                            if (limitKbps > 0) {
                                val expectedMs = (bytesThisRun * 1000L) / (limitKbps.toLong() * 1024L)
                                val elapsedMs = System.currentTimeMillis() - startWallMs
                                if (expectedMs > elapsedMs) {
                                    kotlinx.coroutines.delay((expectedMs - elapsedMs).coerceAtMost(2000L))
                                }
                            }
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= PROGRESS_UPDATE_INTERVAL_MS ||
                                bytesWritten - lastEmitBytes >= PROGRESS_BYTE_STEP
                            ) {
                                val progress = if (totalBytes > 0L) {
                                    (bytesWritten.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                updateTaskProgress(
                                    taskId = task.id,
                                    progress = progress,
                                    bytesDownloaded = bytesWritten,
                                    totalBytes = totalBytes,
                                    persist = false,
                                )
                                lastEmitTime = now
                                lastEmitBytes = bytesWritten
                            }
                        }
                    }
                }

                return finalizePartFile(partFile, finalFile, task.id)
            }
        }
    }

    private suspend fun downloadHlsVideo(
        task: DownloadTask,
        video: Video,
        playlistUrl: String,
        targetDir: File,
        safeEpisode: String,
    ): File {
        val text = fetchText(playlistUrl, video.headers)
        return downloadHlsFromText(task, video, playlistUrl, text, targetDir, safeEpisode)
    }

    private suspend fun downloadHlsFromText(
        task: DownloadTask,
        video: Video,
        playlistUrl: String,
        initialText: String,
        targetDir: File,
        safeEpisode: String,
    ): File {
        if (!initialText.trimStart().startsWith("#EXTM3U")) {
            throw IOException(
                LocaleManager.trOrDefault("desktop_err_hls_invalid", "Invalid HLS playlist (#EXTM3U missing)"),
            )
        }

        val (mediaUrl, mediaText) = resolveMediaPlaylist(playlistUrl, initialText, video)
        val parsed = parseMediaPlaylist(mediaUrl, mediaText)
        if (parsed.segments.isEmpty()) {
            throw IOException(
                LocaleManager.trOrDefault("desktop_err_hls_no_segments", "HLS playlist contains no video segments."),
            )
        }

        val stagingDir = File(tmpRootDir(), task.id)
        stagingDir.mkdirs()

        try {
            val totalSegments = parsed.segments.size + if (parsed.initSegmentUrl != null) 1 else 0
            val completedSegments = AtomicInteger(0)
            val totalBytesAtomic = AtomicLong(0L)
            val keyCache = mutableMapOf<String, ByteArray>()
            val keyCacheLock = Any()
            val segmentSemaphore = Semaphore(SEGMENT_CONCURRENCY)

            val initFile: File? = parsed.initSegmentUrl?.let { initUrl ->
                val dest = File(stagingDir, "init.mp4")
                if (!dest.isFile || dest.length() == 0L) {
                    val bytes = fetchBytes(initUrl, video.headers)
                    dest.writeBytes(bytes)
                }
                completedSegments.incrementAndGet()
                totalBytesAtomic.addAndGet(dest.length())
                dest
            }

            val segmentFiles = coroutineScope {
                parsed.segments.mapIndexed { idx, segment ->
                    async {
                        segmentSemaphore.withPermit {
                            currentCoroutineContext().ensureActive()
                            val segFile = File(stagingDir, "seg_${idx.toString().padStart(5, '0')}.ts")
                            if (!segFile.isFile || segFile.length() == 0L) {
                                val rawBytes = fetchBytes(segment.url, video.headers)
                                val finalBytes = if (segment.key != null) {
                                    val keyBytes = synchronized(keyCacheLock) { keyCache[segment.key.uri] }
                                        ?: fetchBytes(segment.key.uri, video.headers).also { fetched ->
                                            synchronized(keyCacheLock) { keyCache[segment.key.uri] = fetched }
                                        }
                                    decryptAes128(rawBytes, keyBytes, segment.key.iv, segment.sequenceNumber)
                                } else {
                                    rawBytes
                                }
                                val tmpSeg = File(stagingDir, "${segFile.name}.tmp")
                                tmpSeg.writeBytes(finalBytes)
                                if (!tmpSeg.renameTo(segFile)) {
                                    tmpSeg.copyTo(segFile, overwrite = true)
                                    tmpSeg.delete()
                                }
                            }
                            val done = completedSegments.incrementAndGet()
                            val bytes = totalBytesAtomic.addAndGet(segFile.length())
                            val estTotal = if (done > 0) (bytes / done) * totalSegments else 0L
                            updateTaskProgress(
                                taskId = task.id,
                                progress = done.toFloat() / totalSegments.toFloat(),
                                bytesDownloaded = bytes,
                                totalBytes = estTotal,
                                persist = done == totalSegments || done % 10 == 0,
                            )
                            segFile
                        }
                    }
                }.awaitAll()
            }

            currentCoroutineContext().ensureActive()
            val combinedTs = File(stagingDir, "combined.ts")
            FileOutputStream(combinedTs).use { output ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                if (initFile != null && initFile.isFile) {
                    initFile.inputStream().use { input -> copyBuffered(input, output, buffer) }
                }
                segmentFiles.forEach { seg ->
                    currentCoroutineContext().ensureActive()
                    seg.inputStream().use { input -> copyBuffered(input, output, buffer) }
                }
            }

            val finalFile = remuxWithFfmpegOrFallback(combinedTs, targetDir, safeEpisode)
            val finalSize = finalFile.length()
            updateTaskProgress(task.id, 1f, finalSize, finalSize, persist = true)
            return finalFile
        } finally {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
        }
    }

    private suspend fun resolveMediaPlaylist(
        playlistUrl: String,
        playlistText: String,
        video: Video,
    ): Pair<String, String> {
        val lines = playlistText.lineSequence().map { it.trim() }.toList()
        if (lines.none { it.startsWith("#EXT-X-STREAM-INF:") }) {
            return playlistUrl to playlistText
        }

        val variants = mutableListOf<HlsVariant>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val bandwidth = BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull()
                var nextIdx = i + 1
                while (nextIdx < lines.size && (lines[nextIdx].isBlank() || lines[nextIdx].startsWith("#"))) {
                    nextIdx++
                }
                if (nextIdx < lines.size) {
                    val resolvedUrl = resolveRelativeUrl(playlistUrl, lines[nextIdx])
                    variants.add(HlsVariant(resolvedUrl, bandwidth, height))
                    i = nextIdx
                }
            }
            i++
        }

        val preferred = video.resolution?.let { targetRes ->
            variants.firstOrNull { it.height == targetRes }
        } ?: variants.maxByOrNull { it.bandwidth }
            ?: throw IOException(
                LocaleManager.trOrDefault(
                    "desktop_err_hls_no_variants",
                    "No playable variants found in HLS master playlist.",
                ),
            )

        val mediaText = fetchText(preferred.url, video.headers)
        return preferred.url to mediaText
    }

    private fun parseMediaPlaylist(playlistUrl: String, playlistText: String): ParsedHlsPlaylist {
        val segments = mutableListOf<HlsSegment>()
        var currentKey: HlsKey? = null
        var initSegmentUrl: String? = null
        var sequenceNumber = 0L

        playlistText.lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() -> Unit

                line.startsWith("#EXT-X-MEDIA-SEQUENCE:") -> {
                    sequenceNumber = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                }

                line.startsWith("#EXT-X-MAP:") -> {
                    val uri = extractAttribute(line, "URI")
                    if (!uri.isNullOrBlank()) {
                        initSegmentUrl = resolveRelativeUrl(playlistUrl, uri)
                    }
                }

                line.startsWith("#EXT-X-KEY:") -> {
                    val method = extractAttribute(line, "METHOD")?.uppercase(Locale.ROOT)
                    currentKey = when (method) {
                        null, "NONE" -> null

                        "AES-128" -> {
                            val uri = extractAttribute(line, "URI")
                                ?: throw IOException(
                                    LocaleManager.trOrDefault("desktop_err_hls_key", "AES-128 key missing URI in HLS"),
                                )
                            val iv = extractAttribute(line, "IV")
                            HlsKey(uri = resolveRelativeUrl(playlistUrl, uri), iv = iv)
                        }

                        else -> throw IOException(
                            LocaleManager.trOrDefault(
                                "desktop_err_hls_crypto",
                                "Unsupported HLS encryption: %s",
                                method,
                            ),
                        )
                    }
                }

                !line.startsWith("#") -> {
                    segments.add(
                        HlsSegment(
                            url = resolveRelativeUrl(playlistUrl, line),
                            sequenceNumber = sequenceNumber++,
                            key = currentKey,
                        ),
                    )
                }
            }
        }
        return ParsedHlsPlaylist(initSegmentUrl = initSegmentUrl, segments = segments)
    }

    private fun decryptAes128(
        data: ByteArray,
        key: ByteArray,
        ivHex: String?,
        sequenceNumber: Long,
    ): ByteArray {
        val ivBytes = if (!ivHex.isNullOrBlank()) {
            val clean = ivHex.removePrefix("0x").removePrefix("0X").padStart(32, '0')
            ByteArray(16) { idx ->
                clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } else {
            ByteArray(16).also { bytes ->
                var seq = sequenceNumber
                for (i in 15 downTo 8) {
                    bytes[i] = (seq and 0xFFL).toByte()
                    seq = seq shr 8
                }
            }
        }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(ivBytes))
        return cipher.doFinal(data)
    }

    private fun remuxWithFfmpegOrFallback(combinedTs: File, targetDir: File, safeEpisode: String): File {
        val ffmpeg = findFfmpegPath()
        if (ffmpeg != null) {
            val tempMkv = File(targetDir, "$safeEpisode.mkv.tmp")
            val finalMkv = File(targetDir, "$safeEpisode.mkv")
            if (tempMkv.exists()) tempMkv.delete()
            val remuxed = runCatching {
                val process = ProcessBuilder(
                    ffmpeg,
                    "-y",
                    "-i",
                    combinedTs.absolutePath,
                    "-c",
                    "copy",
                    "-loglevel",
                    "error",
                    tempMkv.absolutePath,
                )
                    .redirectErrorStream(true)
                    .start()
                val exit = process.waitFor()
                exit == 0 && tempMkv.isFile && tempMkv.length() > 0L
            }.getOrDefault(false)

            if (remuxed) {
                if (finalMkv.exists()) finalMkv.delete()
                if (!tempMkv.renameTo(finalMkv)) {
                    tempMkv.copyTo(finalMkv, overwrite = true)
                    tempMkv.delete()
                }
                return finalMkv
            }
            tempMkv.delete()
        }

        val finalTs = File(targetDir, "$safeEpisode.ts")
        if (finalTs.exists()) finalTs.delete()
        if (!combinedTs.renameTo(finalTs)) {
            combinedTs.copyTo(finalTs, overwrite = true)
            combinedTs.delete()
        }
        return finalTs
    }

    private fun findFfmpegPath(): String? {
        if (ffmpegChecked) return cachedFfmpegPath
        val isWindows = System.getProperty("os.name").lowercase(Locale.ROOT).contains("win")
        val exeName = if (isWindows) "ffmpeg.exe" else "ffmpeg"
        val pathEnv = System.getenv("PATH").orEmpty()
        val found = pathEnv.split(File.pathSeparator)
            .map { it.trim().trim('"') }
            .filter { it.isNotEmpty() }
            .map { File(it, exeName) }
            .firstOrNull { it.isFile && it.canExecute() }
            ?.absolutePath
        cachedFfmpegPath = found
        ffmpegChecked = true
        return found
    }

    private fun finalizePartFile(partFile: File, finalFile: File, taskId: String): File {
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        val size = finalFile.length()
        updateTaskProgress(taskId, 1f, size, size, persist = true)
        return finalFile
    }

    private suspend fun fetchText(url: String, headers: Headers?): String {
        val requestBuilder = Request.Builder().url(url).get()
        headers?.forEach { (key, value) -> requestBuilder.header(key, value) }
        executeCall(requestBuilder.build()).use { response ->
            if (!response.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "HTTP %d fetching %s", response.code, url),
                )
            }
            return response.body.string()
        }
    }

    private suspend fun fetchBytes(url: String, headers: Headers?): ByteArray {
        val requestBuilder = Request.Builder().url(url).get()
        headers?.forEach { (key, value) -> requestBuilder.header(key, value) }
        executeCall(requestBuilder.build()).use { response ->
            if (!response.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "HTTP %d downloading %s", response.code, url),
                )
            }
            return response.body.bytes()
        }
    }

    private suspend fun executeCall(request: Request): Response = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!cont.isCancelled) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isCancelled) {
                        response.close()
                    } else {
                        cont.resume(response)
                    }
                }
            },
        )
    }

    private fun updateTaskProgress(
        taskId: String,
        progress: Float,
        bytesDownloaded: Long,
        totalBytes: Long,
        persist: Boolean,
    ) {
        val entityToPersist: DownloadQueueEntity?
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val current = tasks[idx]
            if (current.status != DownloadStatus.DOWNLOADING) return
            val updated = current.copy(
                progress = progress.coerceIn(0f, 1f),
                bytesDownloaded = bytesDownloaded.coerceAtLeast(0L),
                totalBytes = totalBytes.coerceAtLeast(0L),
            )
            tasks[idx] = updated
            entityToPersist = if (persist) updated.toEntity(itemUrls[taskId].orEmpty()) else null
            publishStateLocked()
        }
        entityToPersist?.let { extrasStore.upsertDownloadQueueItem(it) }
    }

    private fun markTaskCompleted(taskId: String, outputFile: File) {
        val entity: DownloadQueueEntity?
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val size = if (outputFile.exists()) computeDirSize(outputFile) else tasks[idx].bytesDownloaded
            val updated = tasks[idx].copy(
                status = DownloadStatus.COMPLETED,
                progress = 1f,
                bytesDownloaded = size,
                totalBytes = size,
                errorMessage = null,
            )
            tasks[idx] = updated
            entity = updated.toEntity(itemUrls[taskId].orEmpty(), filePath = outputFile.absolutePath)
            publishStateLocked()
        }
        entity?.let { extrasStore.upsertDownloadQueueItem(it) }
    }

    private fun markTaskError(taskId: String, message: String) {
        val entity: DownloadQueueEntity?
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val current = tasks[idx]
            if (current.status == DownloadStatus.PAUSED) return
            val updated = current.copy(
                status = DownloadStatus.ERROR,
                errorMessage = message,
            )
            tasks[idx] = updated
            entity = updated.toEntity(itemUrls[taskId].orEmpty())
            publishStateLocked()
        }
        entity?.let { extrasStore.upsertDownloadQueueItem(it) }
    }

    private fun handleTaskCancellation(taskId: String) {
        val entity: DownloadQueueEntity?
        synchronized(stateLock) {
            val idx = tasks.indexOfFirst { it.id == taskId }
            if (idx < 0) return
            val current = tasks[idx]
            if (current.status == DownloadStatus.COMPLETED) return
            val targetStatus = if (_isPaused.value || isShutDown) DownloadStatus.PAUSED else DownloadStatus.QUEUED
            val updated = current.copy(status = targetStatus)
            tasks[idx] = updated
            entity = updated.toEntity(itemUrls[taskId].orEmpty())
            publishStateLocked()
        }
        entity?.let { extrasStore.upsertDownloadQueueItem(it) }
    }

    private fun publishStateLocked() {
        _queue.value = tasks.sortedBy { it.orderIndex }
        _activeCount.value = tasks.count { it.status == DownloadStatus.DOWNLOADING }
    }

    private fun getItemUrl(taskId: String): String = synchronized(stateLock) { itemUrls[taskId].orEmpty() }

    private fun cleanupTaskTempFiles(task: DownloadTask) {
        val tmpDir = File(tmpRootDir(), task.id)
        if (tmpDir.exists()) tmpDir.deleteRecursively()
        if (task.mediaType == MediaType.ANIME) {
            val entry = sqlDelight.getEntryById(task.entryId, MediaType.ANIME, extrasStore) ?: return
            val dir = entryDownloadDir(entry)
            val safeName = sanitizeFileName(task.itemName)
            VIDEO_EXTENSIONS.forEach { ext ->
                File(dir, "$safeName.$ext.part").takeIf { it.isFile }?.delete()
            }
            File(dir, "$safeName.part").takeIf { it.isFile }?.delete()
        }
    }

    private fun entryDownloadDir(entry: MediaEntry): File {
        val typeDir = if (entry.mediaType == MediaType.ANIME) "anime" else "manga"
        val sourceName = sanitizeFileName(extensionManager.getSourceName(entry.mediaType, entry.sourceId))
        val titleName = sanitizeFileName(entry.effectiveTitle)
        return File(File(File(downloadRootDir(), typeDir), sourceName), titleName)
    }

    private fun tmpRootDir(): File = File(downloadRootDir(), ".tmp")

    private fun pickPreferredVideo(videos: List<Video>): Video? {
        val valid = videos.filter { it.videoUrl.isNotBlank() && it.videoUrl != "null" }
        return valid.firstOrNull { it.preferred } ?: valid.firstOrNull()
    }

    private fun isLikelyHlsUrl(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return path.endsWith(".m3u8") || path.contains(".m3u8/") || url.contains(".m3u8", ignoreCase = true)
    }

    private fun extractVideoExtension(url: String, contentType: String?): String {
        val pathExt = url.substringBefore('?').substringBefore('#')
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
        if (pathExt in VIDEO_EXTENSIONS) return pathExt
        val type = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when (type) {
            "video/x-matroska" -> "mkv"
            "video/webm" -> "webm"
            "video/mp2t" -> "ts"
            "video/quicktime" -> "mov"
            "video/x-msvideo" -> "avi"
            "video/x-flv" -> "flv"
            "video/x-m4v" -> "m4v"
            else -> "mp4"
        }
    }

    private fun resolveTotalBytes(response: Response, startOffset: Long, contentLength: Long): Long {
        val contentRange = response.header("Content-Range")
        if (!contentRange.isNullOrBlank()) {
            val total = contentRange.substringAfter('/', "").trim().toLongOrNull()
            if (total != null && total > 0L) return total
        }
        return if (contentLength > 0L) startOffset + contentLength else 0L
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        if (relative.startsWith("http://", ignoreCase = true) ||
            relative.startsWith("https://", ignoreCase = true)
        ) {
            return relative
        }
        val base = baseUrl.toHttpUrlOrNull() ?: return relative
        return base.resolve(relative)?.toString() ?: relative
    }

    private fun extractAttribute(line: String, name: String): String? {
        val quoted = Regex("""$name="([^"]+)"""").find(line)?.groupValues?.get(1)
        if (quoted != null) return quoted
        return Regex("""$name=([^,\s]+)""").find(line)?.groupValues?.get(1)
    }

    private fun detectImageExtension(url: String, contentType: String?, bytes: ByteArray): String {
        if (bytes.size >= 12) {
            if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte()) return "png"
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) return "jpg"
            if (bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte()) return "gif"
            if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()
            ) {
                return "webp"
            }
            if (bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
            ) {
                return "avif"
            }
        }
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        when (mime) {
            "image/png" -> return "png"
            "image/webp" -> return "webp"
            "image/gif" -> return "gif"
            "image/avif" -> return "avif"
            "image/bmp" -> return "bmp"
            "image/jpeg", "image/jpg" -> return "jpg"
        }
        val ext = url.substringBefore('?').substringBefore('#')
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
        return if (ext in IMAGE_EXTENSIONS) ext else "jpg"
    }

    private fun buildComicInfoXml(entry: MediaEntry, chapter: ChapterItem, pageCount: Int): String {
        val numberStr = if (chapter.chapterNumber >= 0.0) {
            if (chapter.chapterNumber % 1.0 == 0.0) {
                chapter.chapterNumber.toInt().toString()
            } else {
                chapter.chapterNumber.toString()
            }
        } else {
            ""
        }
        val genres = entry.effectiveGenres.joinToString(", ")
        return buildString {
            appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
            appendLine(
                """<ComicInfo xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" """ +
                    """xmlns:xsd="http://www.w3.org/2001/XMLSchema">""",
            )
            appendLine("  <Title>${escapeXml(chapter.name)}</Title>")
            appendLine("  <Series>${escapeXml(entry.effectiveTitle)}</Series>")
            if (numberStr.isNotEmpty()) {
                appendLine("  <Number>${escapeXml(numberStr)}</Number>")
            }
            entry.effectiveDescription?.takeIf { it.isNotBlank() }?.let {
                appendLine("  <Summary>${escapeXml(it)}</Summary>")
            }
            entry.effectiveAuthor?.takeIf { it.isNotBlank() }?.let {
                appendLine("  <Writer>${escapeXml(it)}</Writer>")
            }
            entry.effectiveArtist?.takeIf { it.isNotBlank() }?.let {
                appendLine("  <Penciller>${escapeXml(it)}</Penciller>")
            }
            if (genres.isNotBlank()) {
                appendLine("  <Genre>${escapeXml(genres)}</Genre>")
            }
            chapter.scanlator?.takeIf { it.isNotBlank() }?.let {
                appendLine("  <Translator>${escapeXml(it)}</Translator>")
            }
            appendLine("  <PageCount>$pageCount</PageCount>")
            appendLine("</ComicInfo>")
        }
    }

    private fun escapeXml(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun DataSaverMode.toDataSaverKind(): DataSaverKind = when (this) {
        DataSaverMode.NONE -> DataSaverKind.NONE
        DataSaverMode.BANDWIDTH_HERO -> DataSaverKind.BANDWIDTH_HERO
        DataSaverMode.WSRV_NL -> DataSaverKind.WSRV_NL
        DataSaverMode.RESMUSH_IT -> DataSaverKind.RESMUSH_IT
    }

    private fun DownloadTask.toEntity(itemUrl: String, filePath: String? = null): DownloadQueueEntity {
        val progressBytes = bytesDownloaded.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val totalBytesInt = totalBytes.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return DownloadQueueEntity(
            id = id,
            mediaType = mediaType,
            entryId = entryId,
            itemId = itemId,
            entryTitle = entryTitle,
            itemName = itemName,
            sourceId = sourceId,
            itemUrl = itemUrl,
            status = status.name,
            progress = progressBytes,
            total = totalBytesInt,
            error = errorMessage,
            filePath = filePath,
        )
    }

    private fun hasImageFiles(dir: File): Boolean =
        dir.listFiles()?.any { it.isFile && it.extension.lowercase(Locale.ROOT) in IMAGE_EXTENSIONS } == true

    private fun pruneEmptyDirs(startDir: File, stopAt: File) {
        var current: File? = startDir
        while (current != null && current.absolutePath != stopAt.absolutePath) {
            val contents = current.listFiles()
            if (contents != null && contents.isEmpty()) {
                val parent = current.parentFile
                current.delete()
                current = parent
            } else {
                break
            }
        }
    }

    private fun computeDirSize(target: File): Long {
        if (!target.exists()) return 0L
        if (target.isFile) return target.length()
        return target.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun copyBuffered(input: InputStream, output: OutputStream, buffer: ByteArray) {
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
        }
    }

    private data class HlsVariant(
        val url: String,
        val bandwidth: Long,
        val height: Int?,
    )

    private data class HlsKey(
        val uri: String,
        val iv: String?,
    )

    private data class HlsSegment(
        val url: String,
        val sequenceNumber: Long,
        val key: HlsKey?,
    )

    private data class ParsedHlsPlaylist(
        val initSegmentUrl: String?,
        val segments: List<HlsSegment>,
    )

    companion object {
        private const val PAGE_CONCURRENCY = 4
        private const val SEGMENT_CONCURRENCY = 4
        private const val IO_BUFFER_SIZE = 32 * 1024
        private const val PROGRESS_UPDATE_INTERVAL_MS = 120L
        private const val PROGRESS_BYTE_STEP = 64L * 1024L

        private val VIDEO_EXTENSIONS = setOf("mkv", "mp4", "ts", "webm", "avi", "mov", "flv", "m4v")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")

        private fun buildTaskId(mediaType: MediaType, entryId: Long, itemId: Long): String =
            "${mediaType.name}_${entryId}_$itemId"
    }
}

private const val MAX_FILENAME_LENGTH = 180
private val INVALID_FILENAME_CHARS = Regex("""[<>:"/\\|?*\u0000-\u001F]""")
private val WHITESPACE_RUN = Regex("""\s+""")
private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")
private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
private val WINDOWS_RESERVED_NAMES = setOf(
    "CON",
    "PRN",
    "AUX",
    "NUL",
    "COM1",
    "COM2",
    "COM3",
    "COM4",
    "COM5",
    "COM6",
    "COM7",
    "COM8",
    "COM9",
    "LPT1",
    "LPT2",
    "LPT3",
    "LPT4",
    "LPT5",
    "LPT6",
    "LPT7",
    "LPT8",
    "LPT9",
)
