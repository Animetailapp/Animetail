package eu.kanade.tachiyomi.ui.browse.anime.source

import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeHomeSection
import kotlinx.coroutines.CancellationException
import tachiyomi.core.common.util.lang.withIOContext

/** The source's own sections, or none when the extension fails to build them. */
suspend fun AnimeCatalogueSource.homeSectionsOrEmpty(): List<AnimeHomeSection> = withIOContext {
    try {
        getHomeSections()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        emptyList()
    }
}
