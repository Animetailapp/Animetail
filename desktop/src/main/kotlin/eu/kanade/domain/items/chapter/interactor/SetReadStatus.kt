package eu.kanade.domain.items.chapter.interactor

import eu.kanade.domain.download.manga.interactor.DeleteChapterDownload
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository

class SetReadStatus(
    private val chapterRepository: ChapterRepository,
    private val deleteChapterDownload: DeleteChapterDownload? = null,
) {
    suspend fun await(read: Boolean, vararg chapters: Chapter): Result {
        val updates = chapters.map { ch ->
            ChapterUpdate(ch.id) {
                this.read = read
                if (!read) this.lastPageRead = 0L
            }
        }
        chapterRepository.updateAllChapters(updates)
        return Result.Success
    }

    suspend fun await(manga: Manga, read: Boolean): Result {
        val chapters = chapterRepository.getChapterByMangaId(manga.id)
        if (read && deleteChapterDownload != null) {
            deleteChapterDownload.awaitAll(manga, manga.source.toString(), *chapters.toTypedArray())
        }
        return await(read, *chapters.toTypedArray())
    }

    sealed interface Result {
        data object Success : Result
        data object NoChapters : Result
    }
}
