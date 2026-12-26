package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure JVM coroutine job coordinator matching Android's `AnimeDownloadJob`.
 */
class AnimeDownloadJob(
    private val downloader: AnimeDownloader,
    private val scope: CoroutineScope,
) {
    private var activeJob: Job? = null

    val isRunning: Boolean
        get() = activeJob?.isActive == true

    fun start() {
        if (isRunning) return
        activeJob = scope.launch {
            downloader.start()
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        downloader.stop()
    }
}
