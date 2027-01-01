package eu.kanade.domain.entries.manga.interactor

import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.source.model.SManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaRemoteUpdate
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.entries.manga.repository.MangaRepository

class UpdateManga(
    private val mangaRepository: MangaRepository,
) {
    suspend fun await(mangaUpdate: MangaUpdate): Boolean =
        mangaRepository.updateManga(mangaUpdate)

    suspend fun awaitAll(mangaUpdates: List<MangaUpdate>): Boolean =
        mangaRepository.updateAllManga(mangaUpdates)

    suspend fun awaitUpdateFromSource(
        localManga: Manga,
        remoteManga: SManga,
        manualFetch: Boolean,
        coverCache: MangaCoverCache? = null,
    ): Boolean {
        val thumbnailChanged = remoteManga.thumbnail_url != null && remoteManga.thumbnail_url != localManga.thumbnailUrl
        val updated = mangaRepository.updateMangaRemote(
            MangaRemoteUpdate(
                id = localManga.id,
                title = remoteManga.title,
                author = remoteManga.author,
                artist = remoteManga.artist,
                description = remoteManga.description,
                genre = remoteManga.getGenres(),
                status = remoteManga.status.toLong(),
                thumbnailUrl = remoteManga.thumbnail_url ?: localManga.thumbnailUrl,
                updateStrategy = remoteManga.update_strategy,
                memo = localManga.memo,
                initialized = true,
                coverLastModified = if (thumbnailChanged) System.currentTimeMillis() else localManga.coverLastModified,
            ),
        )
        if (updated && (manualFetch || thumbnailChanged)) {
            localManga.thumbnailUrl?.let {
                coverCache?.deleteFromCache(it, deleteCustom = false, mangaId = localManga.id)
            }
        }
        return updated
    }
}
