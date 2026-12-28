package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.model.Download
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.concurrent.ExecutorService

/**
 * Pure JVM anime download queue worker matching Android's `AnimeDownloader`.
 */
class AnimeDownloader(
    private val provider: AnimeDownloadProvider,
    private val cache: AnimeDownloadCache,
    private val store: AnimeDownloadStore,
    private val notifier: AnimeDownloadNotifier = AnimeDownloadNotifier(),
    private val issueLog: AnimeDownloadIssueLog? = null,
    private val executor: suspend (AnimeDownload) -> Unit = {},
    private val conditionsProvider: () -> AnimeDownloadConditions? = { null },
    private val deviceStateProvider: () -> AnimeDownloadConditions.DeviceState = {
        AnimeDownloadConditions.DeviceState(
            isOnline = true,
            isWifi = true,
            isUnmetered = true,
            isCharging = true,
        )
    },
) {
    internal val outputCache = FFmpegOutputCache(File(provider.getDownloadsDir(), ".ffmpeg_cache"))

    private val _queue = MutableStateFlow<List<AnimeDownload>>(store.restore())
    val queue: StateFlow<List<AnimeDownload>> = _queue.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun currentHolds(): AnimeDownloadConditions.Holds =
        conditionsProvider()?.holds(deviceStateProvider()) ?: AnimeDownloadConditions.Holds.NONE

    fun ffprobeArgs(): String = SourceProbe.FFPROBE_ARGS

    internal suspend fun probeSource(
        runProbe: suspend (executor: ExecutorService, inputOptions: String) -> String,
    ): SourceProbe = withSingleUseExecutor { probeExecutor ->
        HlsSegmentNames.probe { inputOptions ->
            val raw = runProbe(probeExecutor, inputOptions)
            SourceProbe.parse(raw)
        }
    }

    fun enqueue(downloads: List<AnimeDownload>) {
        if (downloads.isEmpty()) return
        val existingIds = _queue.value.mapTo(mutableSetOf()) { it.episodeId }
        val fresh = downloads.filter { it.episodeId !in existingIds }.onEach {
            it.status = Download.State.QUEUE
        }
        if (fresh.isEmpty()) return
        _queue.update { it + fresh }
        store.addAll(fresh)
    }

    fun enqueuePrioritized(downloads: List<AnimeDownload>, priority: AnimeDownloadPriority) {
        if (downloads.isEmpty()) return
        val existingIds = _queue.value.mapTo(mutableSetOf()) { it.episodeId }
        val fresh = downloads.filter { it.episodeId !in existingIds }.onEach {
            it.status = Download.State.QUEUE
        }
        if (fresh.isEmpty()) return
        _queue.update { current ->
            priority.insert(
                queue = current,
                added = fresh,
                item = { AnimeDownloadPriority.Item(animeId = it.animeId, episodeId = it.episodeId) },
                isDownloading = { it.status == Download.State.DOWNLOADING },
            )
        }
        store.addAll(fresh)
    }

    fun removeFromQueue(episodeId: Long) {
        val target = _queue.value.firstOrNull { it.episodeId == episodeId } ?: return
        _queue.update { it.filterNot { item -> item.episodeId == episodeId } }
        outputCache.delete(episodeId)
        store.remove(target)
    }

    fun clearQueue() {
        _queue.value = emptyList()
        outputCache.clean(emptySet())
        store.clear()
        notifier.onComplete()
    }

    suspend fun start() {
        if (_isRunning.value) return
        _isRunning.value = true
        outputCache.clean(_queue.value.mapTo(mutableSetOf()) { it.episodeId })
        try {
            while (_isRunning.value) {
                val conditions = conditionsProvider()
                val deviceState = deviceStateProvider()
                val next = _queue.value.firstOrNull {
                    it.status == Download.State.QUEUE && conditions?.hold(it.automatic, deviceState) == null
                } ?: break
                next.status = Download.State.DOWNLOADING
                notifier.onProgressChange(next)
                try {
                    executor(next)
                    next.progress = 100
                    next.status = Download.State.DOWNLOADED
                    provider.getEpisodeDir(next.sourceName, next.animeTitle, next.episodeName)
                    cache.addEpisode(next.sourceName, next.animeTitle, next.episodeName)
                    removeFromQueue(next.episodeId)
                } catch (e: Throwable) {
                    val reason = e.failureReason()
                    next.recordFailure(reason)
                    next.status = Download.State.ERROR
                    notifier.onError(reason, next.episodeName)
                    issueLog?.add(
                        animeId = next.animeId,
                        animeTitle = next.animeTitle,
                        episodeName = next.episodeName,
                        sourceName = next.sourceName,
                        error = reason,
                        failedVideos = next.lastFailure?.videos.orEmpty(),
                        outcome = AnimeDownloadIssue.Outcome.FAILED,
                    )
                }
            }
        } finally {
            _isRunning.value = false
            outputCache.clean(_queue.value.mapTo(mutableSetOf()) { it.episodeId })
            notifier.onComplete()
        }
    }

    fun stop() {
        _isRunning.value = false
        notifier.onComplete()
    }
}
