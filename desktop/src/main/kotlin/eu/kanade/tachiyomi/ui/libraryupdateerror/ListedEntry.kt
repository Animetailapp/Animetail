package eu.kanade.tachiyomi.ui.libraryupdateerror

import com.animetail.desktop.data.LibraryUpdateErrorItem

/**
 * Flat UI-ready representation of grouped library update errors.
 */
sealed interface ListedEntry {
    data class Header(val message: String, val count: Int) : ListedEntry
    data class Item(val error: LibraryUpdateErrorItem) : ListedEntry
}

fun buildListedEntries(groups: List<LibraryUpdateErrorGroup>): List<ListedEntry> = buildList {
    groups.forEach { group ->
        add(ListedEntry.Header(message = group.message, count = group.count))
        group.items.forEach { item -> add(ListedEntry.Item(item)) }
    }
}
