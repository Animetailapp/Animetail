package tachiyomi.domain.library.service

/**
 * Whether a manual library update should tell the user that nothing is due today.
 *
 * Only true when the release period is the sole reason the queue is empty: entries excluded by the other
 * restrictions (completed, not caught up, not started, not always-update) say nothing about release days.
 *
 * @param queuedCount entries left to check after every restriction.
 * @param skippedByReleasePeriod entries that passed all the other restrictions and were skipped only
 * because they are outside their release period.
 */
fun isNothingDue(queuedCount: Int, skippedByReleasePeriod: Int): Boolean =
    queuedCount == 0 && skippedByReleasePeriod > 0
