package eu.kanade.tachiyomi.data.library

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

class UpdatingEntriesTest {

    private val watching = category(id = 1, secret = false)
    private val private = category(id = 2, secret = true)

    @Test
    fun `an entry in a secret category is never named`() = runTest {
        val updating = UpdatingEntries<String> { title ->
            when (title) {
                "Secret" -> listOf(private)
                "Secret and watching" -> listOf(watching, private)
                else -> listOf(watching)
            }
        }

        listOf("Frieren", "Secret", "Secret and watching").forEach { updating.start(it) }

        updating.visible shouldBe listOf("Frieren")
        updating.finish("Secret")
        updating.visible shouldBe listOf("Frieren")
        updating.finish("Frieren")
        updating.visible shouldBe emptyList()
    }

    @Test
    fun `an entry without categories is named`() = runTest {
        val updating = UpdatingEntries<String> { emptyList() }

        updating.start("Mushishi")

        updating.visible shouldBe listOf("Mushishi")
    }

    @Test
    fun `an entry made secret during the update is not named once its check starts`() = runTest {
        var categories = listOf(watching)
        val updating = UpdatingEntries<String> { categories }

        categories = listOf(private)
        updating.start("Bocchi")

        updating.visible shouldBe emptyList()
    }

    private fun category(id: Long, secret: Boolean) =
        Category(id = id, name = "Category $id", order = id, flags = 0, hidden = false, secret = secret)
}
