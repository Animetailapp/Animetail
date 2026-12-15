package eu.kanade.tachiyomi.ui.libraryupdateerror

import eu.kanade.tachiyomi.data.library.LibraryUpdateError
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import tachiyomi.domain.category.model.Category

/**
 * The library entries the error list may name right now. An entry can be made secret, or removed
 * from the library, after its error was recorded.
 */
class ListedEntries private constructor(private val visibleIds: Set<Long>, private val secretIds: Set<Long>) {

    /** Seasons have no library row of their own, so they're listed as the anime they belong to. */
    fun lists(error: LibraryUpdateError): Boolean {
        val ids = listOfNotNull(error.entryId, error.parentId)
        return ids.any { it in visibleIds } && ids.none { it in secretIds }
    }

    companion object {
        /** @param rows the library rows, one per entry and category. */
        fun <T> of(
            allCategories: List<Category>,
            rows: List<T>,
            entryId: (T) -> Long,
            categoryId: (T) -> Long,
        ): ListedEntries {
            val visibleIds = SecretCategoryFilter.withoutSecretEntries(allCategories, rows, entryId, categoryId)
                .mapTo(HashSet(), entryId)
            return ListedEntries(visibleIds, secretIds = rows.mapTo(HashSet(), entryId) - visibleIds)
        }
    }
}

/** The errors that may be shown, given the [anime] and [manga] entries that may be named. */
fun listedErrors(
    errors: List<LibraryUpdateError>,
    anime: ListedEntries,
    manga: ListedEntries,
): List<LibraryUpdateError> = errors.filter { error ->
    when (error.type) {
        LibraryUpdateError.EntryType.ANIME -> anime.lists(error)
        LibraryUpdateError.EntryType.MANGA -> manga.lists(error)
    }
}
