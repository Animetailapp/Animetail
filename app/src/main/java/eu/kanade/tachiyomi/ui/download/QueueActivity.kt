package eu.kanade.tachiyomi.ui.download

/** What a download queue is doing, from least to most relevant to the user. */
enum class QueueActivity {
    EMPTY,
    WAITING,
    DOWNLOADING,
    ;

    companion object {
        fun of(queue: List<*>, running: Boolean) = when {
            queue.isEmpty() -> EMPTY
            running -> DOWNLOADING
            else -> WAITING
        }
    }
}

/** The tab the download queue opens on: the busier queue, or anime when both are the same. */
internal fun initialQueuePage(anime: QueueActivity, manga: QueueActivity): Int = if (manga > anime) 1 else 0
