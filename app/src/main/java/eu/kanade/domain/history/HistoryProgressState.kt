package eu.kanade.domain.history

/** What a history row says about how far its item got. */
sealed interface HistoryProgressState {
    /** The item is marked as seen or read, so resuming opens the next one. */
    data object Finished : HistoryProgressState

    /** Nothing worth drawing: an unfinished episode that was not started or whose length is unknown. */
    data object Unknown : HistoryProgressState

    /** Unfinished anime episode with a known length. */
    data class TimeLeft(val fraction: Float, val remainingMillis: Long) : HistoryProgressState

    /** Unfinished manga chapter; [fraction] is null when the page count is unknown. */
    data class Page(val page: Long, val fraction: Float?) : HistoryProgressState
}

fun HistoryEntry.progressState(media: HistoryMedia): HistoryProgressState {
    if (isSeen) return HistoryProgressState.Finished
    val progress = progress ?: return HistoryProgressState.Unknown
    return when (media) {
        HistoryMedia.Anime -> {
            val fraction = progress.fraction
            val remaining = progress.remaining
            if (progress.position > 0 && fraction != null && remaining != null) {
                HistoryProgressState.TimeLeft(fraction, remaining)
            } else {
                HistoryProgressState.Unknown
            }
        }

        HistoryMedia.Manga -> HistoryProgressState.Page(progress.position + 1, progress.fraction)
    }
}

/** How much of the item is done, or null when there is no bar to draw. */
fun HistoryProgressState.progressFraction(): Float? = when (this) {
    is HistoryProgressState.TimeLeft -> fraction
    is HistoryProgressState.Page -> fraction
    else -> null
}
