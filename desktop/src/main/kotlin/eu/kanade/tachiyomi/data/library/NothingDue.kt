package eu.kanade.tachiyomi.data.library

/**
 * Exact JVM port of Android `tachiyomi.domain.library.service.NothingDue`:
 * true only when the release period is the sole reason the update queue is empty.
 */
fun isNothingDue(queuedCount: Int, skippedByReleasePeriod: Int): Boolean =
    queuedCount == 0 && skippedByReleasePeriod > 0
