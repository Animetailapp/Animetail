package eu.kanade.tachiyomi.data.watchparty.episode

import tachiyomi.domain.category.model.Category

/** An anime of the library with what it can be filtered and ordered by. */
data class StoredAnime(
    val anime: PartyAnime,
    val categoryIds: Set<Long>,
    val seenCount: Long,
    val unseenCount: Long,
    val lastSeenAt: Long,
    val addedAt: Long,
    val isDownloaded: Boolean,
)

/** @param categories those with something in them that the user can see. */
data class PartyShelf(val entries: List<StoredAnime>, val categories: List<Category>)

enum class ShelfStatus { Any, Started, NotStarted, Finished, Downloaded }

enum class ShelfOrder { LastSeen, Title, Added }

/** @param categoryId null for all of them. */
data class ShelfFilter(
    val query: String = "",
    val status: ShelfStatus = ShelfStatus.Any,
    val categoryId: Long? = null,
    val order: ShelfOrder = ShelfOrder.LastSeen,
) {
    /** Whether something is left out, apart from what is written. */
    val isNarrowed: Boolean get() = status != ShelfStatus.Any || categoryId != null
}

fun PartyShelf.filtered(filter: ShelfFilter): List<StoredAnime> {
    val query = filter.query.trim()
    return entries.filter { entry ->
        entry.anime.title.contains(query, ignoreCase = true) &&
            (filter.categoryId == null || filter.categoryId in entry.categoryIds) &&
            entry.isIn(filter.status)
    }.sortedWith(filter.order.comparator())
}

private fun StoredAnime.isIn(status: ShelfStatus) = when (status) {
    ShelfStatus.Any -> true
    ShelfStatus.Started -> seenCount > 0 && unseenCount > 0
    ShelfStatus.NotStarted -> seenCount == 0L
    ShelfStatus.Finished -> seenCount > 0 && unseenCount == 0L
    ShelfStatus.Downloaded -> isDownloaded
}

private fun ShelfOrder.comparator(): Comparator<StoredAnime> {
    val byTitle = compareBy<StoredAnime> { it.anime.title.lowercase() }
    return when (this) {
        ShelfOrder.LastSeen -> compareByDescending(StoredAnime::lastSeenAt).then(byTitle)
        ShelfOrder.Title -> byTitle
        ShelfOrder.Added -> compareByDescending(StoredAnime::addedAt).then(byTitle)
    }
}
