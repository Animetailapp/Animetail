package eu.kanade.tachiyomi.ui.player.cast.components.queue

/**
 * Pure JVM helper extensions on [CastQueueSnapshot] (defined in `CastQueueSections.kt`).
 */
fun CastQueueSnapshot.totalCount(): Int =
    played.size + (if (current != null) 1 else 0) + upcoming.size

fun CastQueueSnapshot.isEmptyQueue(): Boolean =
    played.isEmpty() && current == null && upcoming.isEmpty()

fun CastQueueSnapshot.allActiveEntries(): List<CastQueueEntry> =
    buildList {
        addAll(played)
        current?.let(::add)
        addAll(upcoming)
    }
