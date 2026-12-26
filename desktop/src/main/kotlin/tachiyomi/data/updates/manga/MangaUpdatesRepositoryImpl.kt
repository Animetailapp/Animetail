package tachiyomi.data.updates.manga

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.updates.manga.model.MangaUpdatesWithRelations
import tachiyomi.domain.updates.manga.repository.MangaUpdatesRepository

class MangaUpdatesRepositoryImpl(
    private val db: DesktopDatabase,
) : MangaUpdatesRepository {

    override suspend fun awaitWithRead(read: Boolean, after: Long, limit: Long): List<MangaUpdatesWithRelations> =
        query(after, limit).filter { it.read == read }

    override fun subscribeAllMangaUpdates(
        after: Long,
        limit: Long,
        unread: Boolean?,
        started: Boolean?,
        bookmarked: Boolean?,
        hideExcludedScanlators: Boolean,
        includedCategories: List<Long>,
        excludedCategories: List<Long>,
    ): Flow<List<MangaUpdatesWithRelations>> =
        db.changes.map {
            query(after, limit).filter { item ->
                if (unread != null && item.read == unread) return@filter false
                if (started != null && (item.lastPageRead > 0L) != started) return@filter false
                if (bookmarked != null && item.bookmark != bookmarked) return@filter false
                val cats = db.getEntryById(item.mangaId)?.categoryIds.orEmpty()
                if (includedCategories.isNotEmpty() && cats.none { it in includedCategories }) return@filter false
                if (excludedCategories.isNotEmpty() && cats.any { it in excludedCategories }) return@filter false
                true
            }
        }

    override fun subscribeWithRead(read: Boolean, after: Long, limit: Long): Flow<List<MangaUpdatesWithRelations>> =
        db.changes.map { query(after, limit).filter { it.read == read } }

    private fun query(after: Long, limit: Long): List<MangaUpdatesWithRelations> =
        db.getRecentUpdates(MediaType.MANGA, limit = limit.toInt())
            .filter { it.dateFetch >= after }
            .map { u ->
                val entry = db.getEntryById(u.entryId)
                MangaUpdatesWithRelations(
                    mangaId = u.entryId,
                    mangaTitle = u.entryTitle,
                    chapterId = u.itemId,
                    chapterName = u.itemName,
                    scanlator = u.scanlator,
                    chapterUrl = u.itemUrl,
                    read = u.completed,
                    bookmark = u.bookmark,
                    lastPageRead = u.lastSecondOrPage,
                    sourceId = u.sourceId,
                    dateFetch = u.dateFetch,
                    coverData = MangaCover(
                        mangaId = u.entryId,
                        sourceId = u.sourceId,
                        isMangaFavorite = entry?.favorite ?: false,
                        url = u.thumbnailUrl,
                        lastModified = entry?.lastModifiedAt ?: 0L,
                    ),
                )
            }
}
