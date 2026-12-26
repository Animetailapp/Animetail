package eu.kanade.domain.history

enum class HistoryMedia { Anime, Manga }

/**
 * Anime and manga history rows reduced to what the history screen draws, so both tabs share the same
 * grouping, carousel and UI.
 *
 * @property itemId episode or chapter that was opened.
 * @property titleId anime or manga the item belongs to.
 * @property number episode or chapter number; negative when the source gives none.
 * @property itemName episode or chapter name as the source gave it.
 * @property coverData cover model understood by the image loader.
 * @property backdropData wide artwork model understood by the image loader; only anime whose source provides a
 * background have one.
 * @property isSeen whether the episode or chapter is marked as seen or read.
 * @property progress where the item was left, or null when it is seen or read. An opened item that was not advanced
 * has a progress at position 0, so it can still be resumed.
 */
data class HistoryEntry(
    val historyId: Long,
    val itemId: Long,
    val titleId: Long,
    val title: String,
    val sourceName: String,
    val number: Double,
    val itemName: String,
    val viewedAt: Long,
    val coverData: Any,
    val backdropData: Any?,
    val isInLibrary: Boolean,
    val isSeen: Boolean,
    val progress: HistoryProgress?,
    val previewUrl: String? = null,
) {
    val hasNumber: Boolean get() = number >= 0
}

/**
 * Position inside an unfinished item. Anime uses milliseconds and manga pages; [total] is 0 when unknown.
 */
data class HistoryProgress(
    val position: Long,
    val total: Long,
) {
    val fraction: Float?
        get() = if (total > 0) (position.toFloat() / total).coerceIn(0f, 1f) else null

    /** Milliseconds still to play, or null when the total is unknown. */
    val remaining: Long?
        get() = if (total > 0) (total - position).coerceAtLeast(0) else null
}

/** A time left split for display; [hours] is 0 under an hour and both are 0 under a minute. */
data class RemainingTime(val hours: Int, val minutes: Int) {
    val isUnderMinute: Boolean get() = hours == 0 && minutes == 0
}

/** Splits [millis] into hours and minutes, rounding up so it never says 0 min while something is left. */
fun remainingTime(millis: Long): RemainingTime {
    val totalMinutes = ((millis.coerceAtLeast(0) + 59_999) / 60_000).toInt()
    return RemainingTime(hours = totalMinutes / 60, minutes = totalMinutes % 60)
}
