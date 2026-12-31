package eu.kanade.tachiyomi.data.watchparty.episode

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PartyShelfTest {
    private val shelf = PartyShelf(
        entries = listOf(
            entry("Bleach", seen = 3, unseen = 2, lastSeenAt = 10, addedAt = 1, categoryIds = setOf(1, 2)),
            entry("Akira", seen = 0, unseen = 1, lastSeenAt = 0, addedAt = 3, isDownloaded = true),
            entry("Claymore", seen = 26, unseen = 0, lastSeenAt = 20, addedAt = 2),
        ),
        categories = emptyList(),
    )

    private fun titles(filter: ShelfFilter) = shelf.filtered(filter).map { it.anime.title }

    @Test
    fun `it's filtered by what is left to watch, category, download and title`() {
        assertEquals(listOf("Bleach"), titles(ShelfFilter(status = ShelfStatus.Started)))
        assertEquals(listOf("Akira"), titles(ShelfFilter(status = ShelfStatus.NotStarted)))
        assertEquals(listOf("Claymore"), titles(ShelfFilter(status = ShelfStatus.Finished)))
        assertEquals(listOf("Akira"), titles(ShelfFilter(status = ShelfStatus.Downloaded)))
        assertEquals(listOf("Bleach"), titles(ShelfFilter(categoryId = 2)))
        assertEquals(listOf("Claymore"), titles(ShelfFilter(query = " clay ")))
    }

    @Test
    fun `it's ordered by what was seen last, title or when it was added`() {
        assertEquals(listOf("Claymore", "Bleach", "Akira"), titles(ShelfFilter()))
        assertEquals(listOf("Akira", "Bleach", "Claymore"), titles(ShelfFilter(order = ShelfOrder.Title)))
        assertEquals(listOf("Akira", "Claymore", "Bleach"), titles(ShelfFilter(order = ShelfOrder.Added)))
    }

    private fun entry(
        title: String,
        seen: Long,
        unseen: Long,
        lastSeenAt: Long,
        addedAt: Long,
        categoryIds: Set<Long> = setOf(1),
        isDownloaded: Boolean = false,
    ) = StoredAnime(
        PartyAnime(title.hashCode().toLong(), title, "Source", mockk()),
        categoryIds,
        seen,
        unseen,
        lastSeenAt,
        addedAt,
        isDownloaded,
    )
}
