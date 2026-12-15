package eu.kanade.tachiyomi.ui.libraryupdateerror

import eu.kanade.tachiyomi.data.library.LibraryUpdateError

/** Entries that failed with the same [message]. */
data class LibraryUpdateErrorGroup(
    val message: String,
    val errors: List<LibraryUpdateError>,
)

/**
 * Groups [errors] by message, the most common first, since one broken source or network problem
 * usually fails many entries at once.
 */
fun groupUpdateErrors(errors: List<LibraryUpdateError>): List<LibraryUpdateErrorGroup> =
    errors.groupBy { it.message }
        .map { (message, entries) -> LibraryUpdateErrorGroup(message, entries) }
        .sortedByDescending { it.errors.size }
