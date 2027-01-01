package eu.kanade.tachiyomi.data.backup

import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.protobuf.ProtoBuf
import okio.BufferedSource
import okio.buffer
import okio.gzip
import okio.source
import java.io.File
import java.io.IOException

class BackupDecoder(
    private val parser: ProtoBuf = ProtoBuf,
) {
    data class Metadata(
        val mangaCount: Int,
        val animeCount: Int,
        val backup: Backup,
    )

    fun decodeMetadata(file: File): Metadata {
        return read(file) { reader ->
            var mangaCount = 0
            var animeCount = 0
            while (reader.nextEntry()) {
                when (reader.currentEntryType) {
                    BackupReader.EntryType.MANGA -> {
                        reader.skipEntry()
                        mangaCount++
                    }

                    BackupReader.EntryType.ANIME -> {
                        reader.skipEntry()
                        animeCount++
                    }

                    BackupReader.EntryType.NONE -> Unit
                }
            }
            Metadata(mangaCount, animeCount, reader.readMetadata())
        }
    }

    fun <T> decodeMetadata(
        file: File,
        entry: DeserializationStrategy<T>,
        onEntry: (T) -> Unit,
    ): Metadata {
        return read(file) { reader ->
            var mangaCount = 0
            var animeCount = 0
            while (reader.nextEntry()) {
                when (reader.currentEntryType) {
                    BackupReader.EntryType.MANGA -> mangaCount++
                    BackupReader.EntryType.ANIME -> animeCount++
                    BackupReader.EntryType.NONE -> throw IOException("Missing entry type")
                }
                onEntry(reader.readEntry(entry))
            }
            Metadata(mangaCount, animeCount, reader.readMetadata())
        }
    }

    fun decodeMangaEntries(file: File): Flow<BackupManga> = flow {
        read(file) { reader ->
            while (reader.nextEntry()) {
                if (reader.currentEntryType == BackupReader.EntryType.MANGA) {
                    emit(reader.readMangaEntry())
                } else {
                    reader.skipEntry()
                }
            }
        }
    }

    fun decodeAnimeEntries(file: File): Flow<BackupAnime> = flow {
        read(file) { reader ->
            while (reader.nextEntry()) {
                if (reader.currentEntryType == BackupReader.EntryType.ANIME) {
                    emit(reader.readAnimeEntry())
                } else {
                    reader.skipEntry()
                }
            }
        }
    }

    private inline fun <T> read(file: File, block: (BackupReader) -> T): T {
        val raw = file.source().buffer()
        val buffered: BufferedSource = if (isGzipped(raw)) {
            raw.gzip().buffer()
        } else {
            raw
        }
        return buffered.use { src -> block(BackupReader(src, parser)) }
    }

    private fun isGzipped(source: BufferedSource): Boolean {
        val peek = source.peek()
        if (!peek.request(2)) return false
        val b0 = peek.readByte().toInt() and 0xFF
        val b1 = peek.readByte().toInt() and 0xFF
        return b0 == 0x1F && b1 == 0x8B
    }
}
