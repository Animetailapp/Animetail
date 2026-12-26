package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.data.download.model.Download
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pure JVM manga download queue worker matching Android's `MangaDownloader`.
 */
class MangaDownloader(
    private val provider: MangaDownloadProvider,
    private val cache: MangaDownloadCache,
    private val store: MangaDownloadStore,
    private val notifier: MangaDownloadNotifier = MangaDownloadNotifier(),
    private val executor: suspend (MangaDownload) -> Unit = {},
) {
    private val _queue = MutableStateFlow<List<MangaDownload>>(store.restore())
    val queue: StateFlow<List<MangaDownload>> = _queue.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun enqueue(downloads: List<MangaDownload>) {
        if (downloads.isEmpty()) return
        val existingIds = _queue.value.mapTo(mutableSetOf()) { it.chapterId }
        val fresh = downloads.filter { it.chapterId !in existingIds }.onEach {
            it.status = Download.State.QUEUE
        }
        if (fresh.isEmpty()) return
        _queue.update { it + fresh }
        store.addAll(fresh)
    }

    fun removeFromQueue(chapterId: Long) {
        val target = _queue.value.firstOrNull { it.chapterId == chapterId } ?: return
        _queue.update { it.filterNot { item -> item.chapterId == chapterId } }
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
                    provider.getChapterDir(next.sourceName, next.mangaTitle, next.chapterName)
                    cache.addChapter(next.sourceName, next.mangaTitle, next.chapterName)
                    removeFromQueue(next.chapterId)
                } catch (e: Throwable) {
                    val reason = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                    next.errorMessage = reason
                    next.status = Download.State.ERROR
                    notifier.onError(reason, next.chapterName)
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
