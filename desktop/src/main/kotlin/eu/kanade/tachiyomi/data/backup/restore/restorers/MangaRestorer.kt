package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupChapter
import eu.kanade.tachiyomi.data.backup.models.BackupHistory
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.backup.models.BackupTracking

class MangaRestorer {
    data class RestoredMangaPayload(
        val manga: BackupManga,
        val chapters: List<BackupChapter>,
        val categoryIds: List<Long>,
        val history: List<BackupHistory>,
        val tracks: List<BackupTracking>,
    )

    fun mapCategoryIds(
        backup: BackupManga,
        categoryIdMap: Map<Long, Long>,
    ): RestoredMangaPayload {
        return RestoredMangaPayload(
            manga = backup,
            chapters = backup.chapters,
            categoryIds = backup.categories.mapNotNull { categoryIdMap[it] }.distinct(),
            history = backup.history,
            tracks = backup.tracking,
        )
    }

    suspend fun restore(
        backup: BackupManga,
        categoryIdMap: Map<Long, Long>,
        onUpsert: suspend (RestoredMangaPayload) -> Unit,
    ) {
        onUpsert(mapCategoryIds(backup, categoryIdMap))
    }
}
