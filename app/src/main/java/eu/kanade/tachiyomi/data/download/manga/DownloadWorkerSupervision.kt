package eu.kanade.tachiyomi.data.download.manga

/**
 * Tracks which download worker is supervising the downloader, so a start requested while a worker winds down
 * either reaches that worker or gets a new one, never neither.
 *
 * Starting through a running worker and the worker letting go both happen under the same lock: the worker only
 * lets go when the downloader isn't running, and once it has, starts go to a new worker. Letting go takes the
 * [Lease] the worker got when attaching, so a worker that is finishing can't release the one that replaced it.
 */
class DownloadWorkerSupervision {

    class Lease internal constructor()

    private var owner: Lease? = null

    @Synchronized
    fun attach(): Lease = Lease().also { owner = it }

    /**
     * Lets go of the downloader unless [isRunning] says it was started again.
     *
     * @return false if the worker holding [lease] has to keep supervising.
     */
    @Synchronized
    fun detachIfIdle(lease: Lease, isRunning: () -> Boolean): Boolean {
        if (owner !== lease) return true
        if (isRunning()) return false
        owner = null
        return true
    }

    /** @return whether [lease] was still supervising, and so may stop the downloader. */
    @Synchronized
    fun detach(lease: Lease): Boolean {
        if (owner !== lease) return false
        owner = null
        return true
    }

    /**
     * Runs [start] if a worker is supervising.
     *
     * @return false if no worker is, and the caller has to enqueue one.
     */
    @Synchronized
    fun startSupervised(start: () -> Unit): Boolean {
        if (owner == null) return false
        start()
        return true
    }
}
