package eu.kanade.tachiyomi.data.backup.create

import eu.kanade.tachiyomi.data.backup.BackupWriter
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import kotlinx.serialization.protobuf.ProtoBuf
import okio.buffer
import okio.gzip
import okio.sink
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class BackupCreator(
    private val parser: ProtoBuf = ProtoBuf,
) {
    fun createBackup(
        targetFile: File,
        mangaEntries: List<BackupManga>,
        animeEntries: List<BackupAnime>,
        metadata: Backup,
        compressGzip: Boolean = true,
    ): File {
        targetFile.parentFile?.mkdirs()
        val rawSink = targetFile.sink()
        val sink = if (compressGzip) rawSink.gzip().buffer() else rawSink.buffer()
        sink.use { buffered ->
            val writer = BackupWriter(buffered, parser)
            mangaEntries.forEach { writer.writeMangaEntry(it) }
            animeEntries.forEach { writer.writeAnimeEntry(it) }
            writer.writeMetadata(metadata.copy(backupManga = emptyList(), backupAnime = emptyList(), isLegacy = false))
        }
        return targetFile
    }

    companion object {
        private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")

        fun defaultFilename(prefix: String = "animetail"): String {
            return "${prefix}_${LocalDateTime.now().format(fileDateFormatter)}.tachibk"
        }
    }
}
