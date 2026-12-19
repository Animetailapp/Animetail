package eu.kanade.tachiyomi.ui.entries.manga

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CleanEntryTitleTest {

    @Test
    fun `strips square, round, and curly bracket tags`() {
        assertEquals(
            "One Piece",
            cleanEntryTitle("[SubsPlease] One Piece (1080p) {v2}"),
        )
    }

    @Test
    fun `collapses extra whitespace around removed tags`() {
        assertEquals(
            "Dandadan Season 2",
            cleanEntryTitle("  Dandadan   [Official]   Season 2 (2025)  "),
        )
    }

    @Test
    fun `keeps clean titles unchanged`() {
        assertEquals("Frieren: Beyond Journey's End", cleanEntryTitle("Frieren: Beyond Journey's End"))
    }

    @Test
    fun `returns empty string when only tags or whitespace remain`() {
        assertEquals("", cleanEntryTitle("[Group] (Uncensored) {1080p}"))
        assertEquals("", cleanEntryTitle("   "))
    }
}
