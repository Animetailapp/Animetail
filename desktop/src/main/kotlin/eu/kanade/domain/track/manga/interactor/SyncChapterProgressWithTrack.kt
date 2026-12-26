package eu.kanade.domain.track.manga.interactor

import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.track.manga.model.MangaTrack

class SyncChapterProgressWithTrack(
    private val chapterRepository: ChapterRepository,
) {
    suspend fun await(mangaId: Long, remoteTrack: MangaTrack) {
        val chapters = chapterRepository.getChapterByMangaId(mangaId)
        val updates = chapters
            .filter { !it.read && it.chapterNumber >= 0.0 && it.chapterNumber <= remoteTrack.lastChapterRead }
            .map { ch -> ChapterUpdate(ch.id) { read = true } }
        if (updates.isNotEmpty()) {
            chapterRepository.updateAllChapters(updates)
        }
    }
}
