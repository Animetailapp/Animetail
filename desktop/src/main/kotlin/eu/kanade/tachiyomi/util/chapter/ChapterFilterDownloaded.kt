package eu.kanade.tachiyomi.util.chapter

import com.animetail.desktop.data.ChapterItem

fun List<ChapterItem>.filterDownloadedChapters(
    downloadedIds: Set<Long>,
    includeDownloadedOnly: Boolean,
): List<ChapterItem> = if (!includeDownloadedOnly) {
    this
} else {
    filter { it.id in downloadedIds }
}
