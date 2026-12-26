package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupAnimeSource

class AnimeSourcesBackupCreator {
    fun invoke(sourceIds: Set<Long>, nameResolver: (Long) -> String): List<BackupAnimeSource> {
        return sourceIds
            .sorted()
            .map { id -> BackupAnimeSource(name = nameResolver(id), sourceId = id) }
    }
}
