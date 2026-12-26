package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeHistory
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeTracking
import eu.kanade.tachiyomi.data.backup.models.BackupEpisode

class AnimeRestorer {
    data class RestoredAnimePayload(
        val anime: BackupAnime,
        val episodes: List<BackupEpisode>,
        val categoryIds: List<Long>,
        val history: List<BackupAnimeHistory>,
        val tracks: List<BackupAnimeTracking>,
    )

    fun mapCategoryIds(
        backup: BackupAnime,
        categoryIdMap: Map<Long, Long>,
    ): RestoredAnimePayload {
        return RestoredAnimePayload(
            anime = backup,
            episodes = backup.episodes,
            categoryIds = backup.categories.mapNotNull { categoryIdMap[it] }.distinct(),
            history = backup.history,
            tracks = backup.tracking,
        )
    }

    suspend fun restore(
        backup: BackupAnime,
        categoryIdMap: Map<Long, Long>,
        onUpsert: suspend (RestoredAnimePayload) -> Unit,
    ) {
        onUpsert(mapCategoryIds(backup, categoryIdMap))
    }
}
