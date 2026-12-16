package eu.kanade.tachiyomi.ui.download.library.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler

/**
 * Ids of the anime in a secret category.
 *
 * Doesn't reuse `SecretCategoryFilter.withoutSecretEntries` from the library: downloads also include entries outside
 * the library, whose category rows may remain after they were removed, and the library query emits again on every
 * episode change. This query is cheaper and stricter: it looks at the category rows only.
 */
internal fun AnimeDatabaseHandler.secretAnimeIds(): Flow<Set<Long>> =
    subscribeToList { animes_categoriesQueries.getSecretAnimeIds() }
        .map { it.toSet() }
        .distinctUntilChanged()

/** Ids of the manga in a secret category. See [secretAnimeIds]. */
internal fun MangaDatabaseHandler.secretMangaIds(): Flow<Set<Long>> =
    subscribeToList { manga_categoryQueries.getSecretMangaIds() }
        .map { it.toSet() }
        .distinctUntilChanged()
