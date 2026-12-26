package eu.kanade.tachiyomi.ui.libraryupdateerror

import com.animetail.desktop.data.LibraryUpdateErrorItem

/**
 * Errors recorded during library updates grouped by normalized error message.
 */
data class LibraryUpdateErrorGroup(
    val message: String,
    val items: List<LibraryUpdateErrorItem>,
) {
    val count: Int get() = items.size
}
