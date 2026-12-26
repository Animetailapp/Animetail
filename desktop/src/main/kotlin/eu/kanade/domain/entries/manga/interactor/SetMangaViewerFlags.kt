package eu.kanade.domain.entries.manga.interactor

import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.entries.manga.repository.MangaRepository

class SetMangaViewerFlags(
    private val mangaRepository: MangaRepository,
) {
    suspend fun awaitSetReadingMode(id: Long, flag: Long) {
        val manga = mangaRepository.getMangaById(id)
        val updated = (manga.viewerFlags and READING_MODE_MASK.inv()) or flag
        mangaRepository.updateManga(MangaUpdate(id) { viewerFlags = updated })
    }

    suspend fun awaitSetOrientation(id: Long, flag: Long) {
        val manga = mangaRepository.getMangaById(id)
        val updated = (manga.viewerFlags and ORIENTATION_MASK.inv()) or flag
        mangaRepository.updateManga(MangaUpdate(id) { viewerFlags = updated })
    }

    private companion object {
        const val READING_MODE_MASK = 0x00000007L
        const val ORIENTATION_MASK = 0x00000038L
    }
}
