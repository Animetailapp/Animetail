package eu.kanade.tachiyomi.util

import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.entries.manga.model.hasCustomCover
import eu.kanade.domain.entries.manga.model.toSManga
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.source.model.SManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.source.local.entries.manga.isLocal
import tachiyomi.source.local.image.manga.LocalMangaCoverManager
import java.io.InputStream
import kotlin.time.Clock

/**
 * Call before updating [Manga.thumbnail_url] to ensure old cover can be cleared from cache
 */
fun Manga.prepUpdateCover(coverCache: MangaCoverCache, remoteManga: SManga, refreshSameUrl: Boolean): Manga {
    // Never refresh covers if the new url is null, as the current url has possibly become invalid
    val newUrl = remoteManga.thumbnail_url ?: return this

    // Never refresh covers if the url is empty to avoid "losing" existing covers
    if (newUrl.isEmpty()) return this

    if (!refreshSameUrl && thumbnailUrl == newUrl) return this

    return when {
        isLocal() -> {
            this.copy(coverLastModified = Clock.System.now().toEpochMilliseconds())
        }

        hasCustomCover(coverCache) -> {
            coverCache.deleteFromCache(this, false)
            this
        }

        else -> {
            coverCache.deleteFromCache(this, false)
            this.copy(coverLastModified = Clock.System.now().toEpochMilliseconds())
        }
    }
}

/**
 * Clears the cached cover of an entry leaving the library. A custom cover stays while the entry
 * exists in the database, so it is back if the entry is added again.
 */
fun Manga.removeCovers(coverCache: MangaCoverCache): Manga {
    if (!isLocal()) coverCache.deleteFromCache(this, false)
    return this
}

suspend fun Manga.editCover(
    coverManager: LocalMangaCoverManager,
    stream: InputStream,
    updateManga: UpdateManga,
    coverCache: MangaCoverCache,
) {
    if (isLocal()) {
        coverManager.update(toSManga(), stream)
        updateManga.awaitUpdateCoverLastModified(id)
    } else {
        coverCache.setCustomCoverToCache(this, stream)
        updateManga.awaitUpdateCoverLastModified(id)
    }
}
