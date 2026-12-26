package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.model.Download
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
) {
    private val _queue = MutableStateFlow<List<AnimeDownload>>(store.restore())
    val queue: StateFlow<List<AnimeDownload>> = _queue.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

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

    fun removeFromQueue(episodeId: Long) {
        val target = _queue.value.firstOrNull { it.episodeId == episodeId } ?: return
        _queue.update { it.filterNot { item -> item.episodeId == episodeId } }
        store.remove(target)
    }

    fun clearQueue() {
        _queue.value = emptyList()
        store.clear()
        notifier.onComplete()
    }

    suspend fun start() {
        if (_isRunning.value) return
        _isRunning.value = true
        try {
            while (_isRunning.value) {
                val next = _queue.value.firstOrNull { it.status == Download.State.QUEUE } ?: break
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
            notifier.onComplete()
        }
    }

    fun stop() {
        _isRunning.value = false
        notifier.onComplete()
    }
}
