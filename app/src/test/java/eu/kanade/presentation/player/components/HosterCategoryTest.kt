package eu.kanade.presentation.player.components

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HosterCategoryTest {

    @Test
    fun `tag as prefix, suffix or inside brackets`() {
        assertTrue(HosterCategory.Latin.matches("LAT Voe"))
        assertTrue(HosterCategory.Latin.matches("[LAT] StreamWish"))
        assertTrue(HosterCategory.Latin.matches("Voe [LAT]"))
        assertTrue(HosterCategory.Latin.matches("Okru - Latino"))
        assertTrue(HosterCategory.Subtitled.matches("Streamtape (Sub)"))
        assertTrue(HosterCategory.Subtitled.matches("Voe-Subs"))
    }

    @Test
    fun `dubbed names`() {
        assertTrue(HosterCategory.Dubbed.matches("English Dub"))
        assertTrue(HosterCategory.Dubbed.matches("Dubbed Voe"))
        assertTrue(HosterCategory.Dubbed.matches("Voe (Doblado)"))
    }

    @Test
    fun `tag inside a longer word does not count`() {
        assertFalse(HosterCategory.Castilian.matches("Español"))
        assertFalse(HosterCategory.Castilian.matches("Voes"))
        assertFalse(HosterCategory.Subtitled.matches("Substream"))
        assertFalse(HosterCategory.Latin.matches("Platinum"))
        assertTrue(HosterCategory.Castilian.matches("Voe ES"))
    }
}
