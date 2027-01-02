package eu.kanade.presentation.player.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ServerSourceLabelsTest {

    @Test
    fun `unique names stay as they are`() {
        val labels = sourceLabels(listOf(SourceIdentity(1, "AnimeAV1", "es"), SourceIdentity(2, "Hianime", "en")))

        assertEquals(mapOf(1L to "AnimeAV1", 2L to "Hianime"), labels)
    }

    @Test
    fun `same name in different languages gets the language`() {
        val labels = sourceLabels(listOf(SourceIdentity(1, "Site", "es"), SourceIdentity(2, "site", "en")))

        assertEquals("Site (ES)", labels[1L])
        assertEquals("site (EN)", labels[2L])
    }

    @Test
    fun `same name and language falls back to the id`() {
        val labels = sourceLabels(listOf(SourceIdentity(1, "Site", "es"), SourceIdentity(2, "Site", "es")))

        assertEquals("Site (1)", labels[1L])
        assertEquals("Site (2)", labels[2L])
    }
}
