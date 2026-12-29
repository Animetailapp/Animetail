package tachiyomi.data.updates.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.updates.manga.model.MangaUpdatesWithRelations
import tachiyomi.domain.updates.manga.repository.MangaUpdatesRepository

class MangaUpdatesRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) : MangaUpdatesRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore)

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
        sqlDelight.changes.map {
            val base = query(after, limit)
            val mangaIds = base.map { it.mangaId }.distinct()
            val catsByManga = sqlDelight.getCategoryIdsByEntryIds(MediaType.MANGA, mangaIds)
            val excludedByManga = if (hideExcludedScanlators) {
                sqlDelight.getExcludedScanlatorsByMangaIds(mangaIds)
            } else {
                emptyMap()
            }
            base.filter { item ->
                if (unread != null && item.read == unread) return@filter false
                if (started != null && (item.lastPageRead > 0L) != started) return@filter false
                if (bookmarked != null && item.bookmark != bookmarked) return@filter false
                if (hideExcludedScanlators && item.scanlator != null &&
                    item.scanlator in excludedByManga[item.mangaId].orEmpty()
                ) {
                    return@filter false
                }
                val cats = catsByManga[item.mangaId].orEmpty()
                if (includedCategories.isNotEmpty() && cats.none { it in includedCategories }) return@filter false
                if (excludedCategories.isNotEmpty() && cats.any { it in excludedCategories }) return@filter false
                true
            }
        }

    override fun subscribeWithRead(read: Boolean, after: Long, limit: Long): Flow<List<MangaUpdatesWithRelations>> =
        sqlDelight.changes.map { query(after, limit).filter { it.read == read } }

    private fun query(after: Long, limit: Long): List<MangaUpdatesWithRelations> {
        val updates = sqlDelight.getRecentUpdates(MediaType.MANGA, limit = limit.toInt(), extrasStore = extrasStore)
            .filter { it.dateFetch >= after }
        val mangasById = sqlDelight.getFavoriteMangaRows().associateBy { it.id }
        return updates.map { u ->
            val manga = mangasById[u.entryId]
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
                    isMangaFavorite = manga?.user_favorite_at != null,
                    url = u.thumbnailUrl,
                    lastModified = manga?.state_cover_last_modified ?: 0L,
                ),
            )
        }
    }
}
