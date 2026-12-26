package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupSource

class MangaSourcesBackupCreator {
    fun invoke(sourceIds: Set<Long>, nameResolver: (Long) -> String): List<BackupSource> {
        return sourceIds
            .sorted()
            .map { id -> BackupSource(name = nameResolver(id), sourceId = id) }
    }
}
