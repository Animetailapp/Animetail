package eu.kanade.tachiyomi.data.download.manga

/**
 * Tracks whether a download worker is supervising the downloader, so a start requested while the worker winds down
 * either reaches that worker or gets a new one, never neither.
 *
 * Starting through a running worker and the worker letting go both happen under the same lock: the worker only
 * lets go when the downloader isn't running, and once it has, starts go to a new worker.
 */
class DownloadWorkerSupervision {

    private var supervised = false

    @Synchronized
    fun attach() {
        supervised = true
    }

    /**
     * Lets go of the downloader unless [isRunning] says it was started again.
     *
     * @return false if the worker has to keep supervising.
     */
    @Synchronized
    fun detachIfIdle(isRunning: () -> Boolean): Boolean {
        if (isRunning()) return false
        supervised = false
        return true
    }

    @Synchronized
    fun detach() {
        supervised = false
    }

    /**
     * Runs [start] if a worker is supervising.
     *
     * @return false if no worker is, and the caller has to enqueue one.
     */
    @Synchronized
    fun startSupervised(start: () -> Unit): Boolean {
        if (!supervised) return false
        start()
        return true
    }
}
