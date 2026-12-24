package eu.kanade.tachiyomi.data.connections.discord

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

class DiscordHiddenCategoriesTest {

    private val watching = category(id = 1)
    private val secret = category(id = 2, secret = true)

    @Test
    fun `an entry in a secret category is hidden even if nothing was chosen in the settings`() {
        assertTrue(listOf(watching, secret).areHidden(emptySet()))
    }

    @Test
    fun `an entry is hidden by the categories chosen in the settings`() {
        assertTrue(listOf(watching).areHidden(setOf("1")))
        assertFalse(listOf(watching).areHidden(setOf("3")))
    }

    @Test
    fun `an entry without categories is hidden when the default category is chosen`() {
        assertTrue(emptyList<Category>().areHidden(setOf("0")))
        assertFalse(emptyList<Category>().areHidden(setOf("1")))
    }

    private fun category(id: Long, secret: Boolean = false) =
        Category(id = id, name = "", order = 0, flags = 0, hidden = false, secret = secret)
}
