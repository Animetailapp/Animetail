package eu.kanade.tachiyomi.data.download.manga

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure JVM coroutine job coordinator matching Android's `MangaDownloadJob`.
 */
class MangaDownloadJob(
    private val downloader: MangaDownloader,
    private val scope: CoroutineScope,
    private val supervision: DownloadWorkerSupervision = DownloadWorkerSupervision(),
) {
    private var activeJob: Job? = null

    @Volatile
    private var activeLease: DownloadWorkerSupervision.Lease? = null

    val isRunning: Boolean
        get() = activeJob?.isActive == true

    fun start() {
        if (supervision.startSupervised { if (!downloader.isRunning.value) launchWorker() }) return
        launchWorker()
    }

    private fun launchWorker() {
        val lease = supervision.attach()
        activeLease = lease
        activeJob = scope.launch {
            try {
                downloader.start()
            } finally {
                val shouldClear = supervision.detachIfIdle(lease) { downloader.isRunning.value }
                if (shouldClear && activeLease === lease) {
                    activeLease = null
                }
            }
        }
    }

    fun stop() {
        val lease = activeLease
        if (lease != null && !supervision.detach(lease)) return
        activeLease = null
        activeJob?.cancel()
        activeJob = null
        downloader.stop()
    }
}
