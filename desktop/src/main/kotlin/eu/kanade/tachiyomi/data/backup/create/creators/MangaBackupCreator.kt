package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupChapter
import eu.kanade.tachiyomi.data.backup.models.BackupHistory
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.backup.models.BackupTracking
import eu.kanade.tachiyomi.data.backup.models.toBackupChapter
import eu.kanade.tachiyomi.data.backup.models.toBackupTracking
import mihon.core.common.extensions.toByteArray
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.track.manga.model.MangaTrack

data class MangaBackupSourceData(
    val manga: Manga,
    val chapters: List<Chapter> = emptyList(),
    val categoryIds: List<Long> = emptyList(),
    val history: List<BackupHistory> = emptyList(),
    val tracks: List<MangaTrack> = emptyList(),
)

class MangaBackupCreator {
    fun backupManga(
        data: MangaBackupSourceData,
        includeChapters: Boolean = true,
        includeCategories: Boolean = true,
        includeHistory: Boolean = true,
        includeTracking: Boolean = true,
    ): BackupManga {
        val manga = data.manga
        val chapters: List<BackupChapter> = if (includeChapters) {
            data.chapters.map { it.toBackupChapter() }
        } else {
            emptyList()
        }
        val tracks: List<BackupTracking> = if (includeTracking) {
            data.tracks.map { it.toBackupTracking() }
        } else {
            emptyList()
        }
        return BackupManga(
            source = manga.source,
            url = manga.url,
            title = manga.ogTitle,
            artist = manga.ogArtist,
            author = manga.ogAuthor,
            description = manga.ogDescription,
            genre = manga.ogGenre.orEmpty(),
            status = manga.ogStatus.toInt(),
            thumbnailUrl = manga.thumbnailUrl,
            dateAdded = manga.favoriteAt ?: 0L,
            chapters = chapters,
            categories = if (includeCategories) data.categoryIds else emptyList(),
            tracking = tracks,
            favorite = manga.favoriteAt != null,
            chapterFlags = manga.chapterFlags.toInt(),
            viewer_flags = manga.viewerFlags.toInt(),
            history = if (includeHistory) data.history else emptyList(),
            updateStrategy = manga.updateStrategy,
            notes = manga.notes,
            initialized = manga.initialized,
            memo = manga.memo.toByteArray(),
        )
    }
}
