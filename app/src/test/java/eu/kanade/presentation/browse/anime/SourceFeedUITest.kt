package eu.kanade.presentation.browse.anime

import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class SourceFeedUITest {

    @Test
    fun `source section ids stay below Latest and Browse and are unique`() {
        val ids = (0..2).map { SourceFeedUI.SourceSection(it, "Row $it", AnimeFilterList(), null).id }

        assertEquals(listOf(-3L, -4L, -5L), ids)
    }

    @Test
    fun `withResults keeps the section id and its filters`() {
        val filters = AnimeFilterList()
        val section = SourceFeedUI.SourceSection(1, "Row", filters, null)

        val loaded = section.withResults(emptyList()) as SourceFeedUI.SourceSection

        assertEquals(section.id, loaded.id)
        assertSame(filters, loaded.filters)
        assertEquals(emptyList<Any>(), loaded.results)
    }
}
