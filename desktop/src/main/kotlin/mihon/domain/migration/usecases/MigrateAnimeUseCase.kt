package mihon.domain.migration.usecases

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.MigrationCandidate
import com.animetail.desktop.extensions.MigrationFlags
import com.animetail.desktop.extensions.MigrationService

class MigrateAnimeUseCase(
    private val migrationService: MigrationService,
) {
    suspend operator fun invoke(
        sourceEntry: MediaEntry,
        candidate: MigrationCandidate,
        flags: MigrationFlags,
    ): MediaEntry {
        require(sourceEntry.mediaType == MediaType.ANIME) {
            "Expected ANIME entry but received ${sourceEntry.mediaType}"
        }
        return migrationService.migrate(
            sourceEntry = sourceEntry,
            candidate = candidate,
            flags = flags,
        )
    }
}
