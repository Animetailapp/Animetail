package tachiyomi.domain.updates.model

/** One-tap filter shown above the updates list; only one is active at a time. */
enum class UpdatesQuickFilter {
    ALL,
    UNSEEN,
    STARTED,
    DOWNLOADED,
    ;

    /**
     * Whether an update passes this filter.
     *
     * @param started the update has some progress, whether or not it is finished.
     */
    fun matches(seen: Boolean, started: Boolean, downloaded: Boolean): Boolean {
        return when (this) {
            ALL -> true
            UNSEEN -> !seen
            STARTED -> !seen && started
            DOWNLOADED -> downloaded
        }
    }
}
