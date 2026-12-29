package tachiyomi.data.items.chapter

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import data.Chapter as DbChapter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mihon.domain.upcoming.model.Release
import tachiyomi.data.items.chapter.ChapterSanitizer.sanitize
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.ChapterRemoteUpdate
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository

class ChapterRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    @Suppress("UNUSED_PARAMETER") private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : ChapterRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveMangaId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.MANGA) ?: id

    override suspend fun updateChapter(chapterUpdate: ChapterUpdate) {
        sqlDelight.updateChapterById(
            chapterId = chapterUpdate.id,
            read = chapterUpdate.read,
            bookmark = chapterUpdate.bookmark,
            lastPageRead = chapterUpdate.lastPageRead,
            dateUploadOverride = chapterUpdate.dateUploadOverride,
        )
        legacyDb?.let { db ->
            val ch = sqlDelight.getChapterById(chapterUpdate.id) ?: return@let
            val legacyMangaId = db.resolveLegacyEntryId(ch.manga_id, MediaType.MANGA)
            val legacyCh = db.getChapters(legacyMangaId).firstOrNull { it.url == ch.remote_url } ?: return@let
            chapterUpdate.read?.let { db.setChapterRead(legacyCh.id, it) }
            chapterUpdate.bookmark?.let { db.setChapterBookmark(legacyCh.id, it) }
            chapterUpdate.dateUploadOverride?.let { db.setChapterDateOverride(legacyCh.id, it) }
            chapterUpdate.lastPageRead?.let { page ->
                db.updateChapterProgress(
                    chapterId = legacyCh.id,
                    lastPageRead = page,
                    read = chapterUpdate.read ?: legacyCh.read,
                )
            }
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
        if (removedIds.isNotEmpty()) {
            sqlDelight.removeChaptersByIds(removedIds)
        }
        updated.forEach { upd ->
            sqlDelight.updateChapterRemoteById(
                chapterId = upd.id,
                name = upd.name,
                scanlator = upd.scanlator,
                chapterNumber = upd.chapterNumber,
                sourceOrder = upd.sourceOrder,
                dateUpload = upd.dateUpload,
                memo = upd.memo,
            )
        }
        val grouped = added.groupBy { resolveMangaId(it.mangaId) }
        grouped.forEach { (mangaId, chapters) ->
            val mangaTitle = sqlDelight.getMangaById(mangaId)?.remote_title.orEmpty()
            sqlDelight.upsertChaptersByMangaId(
                mangaId = mangaId,
                chapters = chapters.map { ch ->
                    val sanitizedName = if (mangaTitle.isNotBlank()) ch.name.sanitize(mangaTitle) else ch.name
                    ch.copy(mangaId = mangaId, name = sanitizedName.ifBlank { ch.name }).toItem()
                },
            )
        }
        return grouped.keys.flatMap { sqlDelight.getChaptersByMangaId(it, false).map { row -> row.toDomain() } }
    }

    override suspend fun getChapterByMangaId(mangaId: Long, applyScanlatorFilter: Boolean): List<Chapter> =
        sqlDelight.getChaptersByMangaId(resolveMangaId(mangaId), applyScanlatorFilter).map { it.toDomain() }

    override suspend fun getChaptersByMangaIds(mangaIds: List<Long>): Map<Long, List<Chapter>> {
        val resolvedByOrig = mangaIds.associateWith { resolveMangaId(it) }
        val byResolved = sqlDelight.getChaptersByMangaIds(resolvedByOrig.values.distinct())
        return mangaIds.associateWith { id -> byResolved[resolvedByOrig[id]].orEmpty().map { it.toDomain() } }
    }

    override suspend fun getScanlatorsByMangaId(mangaId: Long): List<String> =
        sqlDelight.getScanlatorsByMangaId(resolveMangaId(mangaId))

    override fun getScanlatorsByMangaIdAsFlow(mangaId: Long): Flow<List<String>> =
        sqlDelight.changes.map { getScanlatorsByMangaId(mangaId) }

    override suspend fun getBookmarkedChaptersByMangaId(mangaId: Long): List<Chapter> =
        sqlDelight.getBookmarkedChaptersByMangaId(resolveMangaId(mangaId)).map { it.toDomain() }

    override suspend fun getChapterById(id: Long): Chapter? =
        sqlDelight.getChapterById(id)?.toDomain()

    override fun getRecentReleasesOfLibrary(since: Long): Flow<Map<Long, List<Release>>> =
        sqlDelight.changes.map {
            sqlDelight.getRecentChapterReleases(since)
                .groupBy({ it.manga_id }) { Release(number = it.remote_chapter_number, uploadedAt = it.remote_date_upload) }
        }

    override fun getChapterByMangaIdAsFlow(mangaId: Long, applyScanlatorFilter: Boolean): Flow<List<Chapter>> =
        sqlDelight.changes.map { getChapterByMangaId(mangaId, applyScanlatorFilter) }

    override suspend fun getChapterByUrlAndMangaId(url: String, mangaId: Long): Chapter? =
        sqlDelight.getChapterByUrlAndMangaId(url, resolveMangaId(mangaId))?.toDomain()

    private fun DbChapter.toDomain() = ChapterMapper.mapChapter(
        id = id,
        mangaId = manga_id,
        url = remote_url,
        name = remote_name,
        scanlator = remote_scanlator,
        read = user_read,
        bookmark = user_bookmark,
        lastPageRead = user_last_page_read,
        chapterNumber = remote_chapter_number,
        sourceOrder = remote_order,
        dateFetch = state_date_fetch,
        dateUpload = remote_date_upload,
        dateUploadOverride = user_date_upload_override,
        memo = remote_memo,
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
