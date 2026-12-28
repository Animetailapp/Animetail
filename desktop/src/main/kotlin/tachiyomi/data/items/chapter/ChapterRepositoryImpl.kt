package tachiyomi.data.items.chapter

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import mihon.domain.upcoming.model.Release
import tachiyomi.data.items.chapter.ChapterSanitizer.sanitize
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.data.items.chapter.ChapterSanitizer.sanitize
import tachiyomi.domain.items.chapter.model.ChapterRemoteUpdate
import tachiyomi.data.items.chapter.ChapterSanitizer.sanitize
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository

class ChapterRepositoryImpl(
    private val db: DesktopDatabase,
) : ChapterRepository {

    override suspend fun updateChapter(chapterUpdate: ChapterUpdate) {
        chapterUpdate.read?.let { db.setChapterRead(chapterUpdate.id, it) }
        chapterUpdate.bookmark?.let { db.setChapterBookmark(chapterUpdate.id, it) }
        chapterUpdate.dateUploadOverride?.let { db.setChapterDateOverride(chapterUpdate.id, it) }
        chapterUpdate.lastPageRead?.let { page ->
            db.updateChapterProgress(
                chapterId = chapterUpdate.id,
                lastPageRead = page,
                read = chapterUpdate.read ?: false,
            )
        }
    }

    override suspend fun updateAllChapters(chapterUpdates: List<ChapterUpdate>) {
        chapterUpdates.forEach { updateChapter(it) }
    }

    override suspend fun updateFromRemote(
        removedIds: List<Long>,
        added: List<Chapter>,
        updated: List<ChapterRemoteUpdate>,
    ): List<Chapter> {
        val grouped = added.groupBy { it.mangaId }
        grouped.forEach { (mangaId, chapters) ->
            val mangaTitle = db.getEntryById(mangaId)?.title.orEmpty()
            db.upsertChapters(
                mangaId = mangaId,
                chapters = chapters.map { ch ->
                    val sanitizedName = if (mangaTitle.isNotBlank()) ch.name.sanitize(mangaTitle) else ch.name
                    ch.copy(name = sanitizedName.ifBlank { ch.name }).toItem()
                },
            )
        }
        return grouped.keys.flatMap { getChapterByMangaId(it) }
    }

    override suspend fun getChapterByMangaId(mangaId: Long, applyScanlatorFilter: Boolean): List<Chapter> =
        db.getChapters(mangaId).map { it.toDomain() }

    override suspend fun getChaptersByMangaIds(mangaIds: List<Long>): Map<Long, List<Chapter>> =
        mangaIds.associateWith { getChapterByMangaId(it) }

    override suspend fun getScanlatorsByMangaId(mangaId: Long): List<String> =
        db.getChapters(mangaId).mapNotNull { it.scanlator?.takeIf { s -> s.isNotBlank() } }.distinct().sorted()

    override fun getScanlatorsByMangaIdAsFlow(mangaId: Long): Flow<List<String>> =
        db.changes.map { getScanlatorsByMangaId(mangaId) }

    override suspend fun getBookmarkedChaptersByMangaId(mangaId: Long): List<Chapter> =
        db.getChapters(mangaId).filter { it.bookmark }.map { it.toDomain() }

    override suspend fun getChapterById(id: Long): Chapter? =
        db.getAllEntries(MediaType.MANGA).firstNotNullOfOrNull { entry ->
            db.getChapters(entry.id).firstOrNull { it.id == id }?.toDomain()
        }

    override fun getRecentReleasesOfLibrary(since: Long): Flow<Map<Long, List<Release>>> =
        db.changes.map {
            db.getLibraryEntries(MediaType.MANGA).associate { entry ->
                entry.id to db.getChapters(entry.id)
                    .filter { it.dateUpload >= since }
                    .map { Release(number = it.chapterNumber, uploadedAt = it.dateUpload) }
            }
        }

    override fun getChapterByMangaIdAsFlow(mangaId: Long, applyScanlatorFilter: Boolean): Flow<List<Chapter>> =
        db.changes.map { getChapterByMangaId(mangaId, applyScanlatorFilter) }

    override suspend fun getChapterByUrlAndMangaId(url: String, mangaId: Long): Chapter? =
        db.getChapterByUrl(mangaId, url)?.toDomain()

    private fun ChapterItem.toDomain() = ChapterMapper.mapChapter(
        id = id,
        mangaId = mangaId,
        url = url,
        name = name,
        scanlator = scanlator,
        read = read,
        bookmark = bookmark,
        lastPageRead = lastPageRead,
        chapterNumber = chapterNumber,
        sourceOrder = sourceOrder,
        dateFetch = dateFetch,
        dateUpload = dateUpload,
        dateUploadOverride = dateUploadOverride,
        memo = JsonObject.EMPTY,
    )

    private fun Chapter.toItem() = ChapterItem(
        id = if (id > 0L) id else 0L,
        mangaId = mangaId,
        url = url,
        name = name,
        chapterNumber = chapterNumber,
        scanlator = scanlator,
        read = read,
        bookmark = bookmark,
        lastPageRead = lastPageRead,
        dateFetch = dateFetch,
        dateUpload = dateUpload,
        dateUploadOverride = dateUploadOverride,
        sourceOrder = sourceOrder,
    )
}
