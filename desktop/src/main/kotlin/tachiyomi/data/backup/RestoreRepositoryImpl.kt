package tachiyomi.data.backup

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import tachiyomi.domain.backup.model.RestoredManga
import tachiyomi.domain.backup.repository.RestoreRepository
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaUpdate

class RestoreRepositoryImpl(
    @Suppress("UNUSED_PARAMETER") private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
) : RestoreRepository {
    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore)

    override suspend fun restoreManga(
        entries: List<RestoredManga>,
        update: suspend (Manga) -> MangaUpdate,
    ) {
        // Backup restore pipeline is executed transactionally via desktop BackupRestorer / BackupManager.
    }
}
