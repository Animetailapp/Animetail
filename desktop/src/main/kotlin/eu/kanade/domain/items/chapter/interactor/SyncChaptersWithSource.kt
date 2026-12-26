package eu.kanade.domain.items.chapter.interactor

import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.repository.ChapterRepository

class SyncChaptersWithSource(
    private val chapterRepository: ChapterRepository,
) {
    suspend fun await(rawSourceChapters: List<SChapter>, manga: Manga): List<Chapter> {
        val existingByUrl = chapterRepository.getChapterByMangaId(manga.id).associateBy { it.url }
        val now = System.currentTimeMillis()
        val toAdd = rawSourceChapters.mapIndexedNotNull { idx, remote ->
            if (remote.url in existingByUrl) return@mapIndexedNotNull null
            Chapter(
                id = -1L,
                mangaId = manga.id,
                read = false,
                bookmark = false,
                lastPageRead = 0L,
                dateFetch = now,
                sourceOrder = idx.toLong(),
                url = remote.url,
                name = remote.name,
                dateUpload = remote.date_upload,
                chapterNumber = remote.chapter_number.toDouble(),
                scanlator = remote.scanlator,
                dateUploadOverride = 0L,
                memo = JsonObject.EMPTY,
            )
        }
        return if (toAdd.isNotEmpty()) {
            chapterRepository.updateFromRemote(removedIds = emptyList(), added = toAdd, updated = emptyList())
        } else {
            emptyList()
        }
    }
}
