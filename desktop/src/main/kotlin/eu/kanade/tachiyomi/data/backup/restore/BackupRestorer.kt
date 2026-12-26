package eu.kanade.tachiyomi.data.backup.restore

import eu.kanade.tachiyomi.data.backup.BackupDecoder
import eu.kanade.tachiyomi.data.backup.BackupNotifier
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import kotlinx.coroutines.flow.toList
import java.io.File

data class RestoreSummary(
    val mangaRestored: Int,
    val animeRestored: Int,
    val errors: List<Pair<String, String>>,
)

class BackupRestorer(
    private val decoder: BackupDecoder = BackupDecoder(),
    private val notifier: BackupNotifier = BackupNotifier(),
) {
    suspend fun restore(
        file: File,
        onMetadata: suspend (Backup) -> Unit = {},
        onManga: suspend (BackupManga) -> Unit = {},
        onAnime: suspend (BackupAnime) -> Unit = {},
    ): RestoreSummary {
        val metadata = decoder.decodeMetadata(file)
        val total = metadata.mangaCount + metadata.animeCount
        var progress = 0
        val errors = mutableListOf<Pair<String, String>>()

        onMetadata(metadata.backup)

        val mangaEntries = decoder.decodeMangaEntries(file).toList()
        var mangaOk = 0
        for (entry in mangaEntries) {
            progress++
            notifier.showRestoreProgress(entry.title, progress, total)
            runCatching { onManga(entry) }
                .onSuccess { mangaOk++ }
                .onFailure { err -> errors.add(entry.title to (err.message ?: "Restore error")) }
        }

        val animeEntries = decoder.decodeAnimeEntries(file).toList()
        var animeOk = 0
        for (entry in animeEntries) {
            progress++
            notifier.showRestoreProgress(entry.title, progress, total)
            runCatching { onAnime(entry) }
                .onSuccess { animeOk++ }
                .onFailure { err -> errors.add(entry.title to (err.message ?: "Restore error")) }
        }

        notifier.showRestoreComplete(errors.size, null)
        return RestoreSummary(
            mangaRestored = mangaOk,
            animeRestored = animeOk,
            errors = errors,
        )
    }
}
