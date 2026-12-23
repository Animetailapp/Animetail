package tachiyomi.domain.history.manga.model

import tachiyomi.domain.entries.manga.model.MangaCover
import java.util.Date

/**
 * One read chapter in the history, with the reading state needed to resume it.
 *
 * Unlike [MangaHistoryWithRelations], every chapter of a manga is listed, not only the latest one.
 */
data class MangaHistoryEntry(
    val id: Long,
    val chapterId: Long,
    val mangaId: Long,
    val title: String,
    val chapterNumber: Double,
    val chapterName: String,
    val readAt: Date,
    val chapterRead: Boolean,
    val lastPageRead: Long,
    val coverData: MangaCover,
)
