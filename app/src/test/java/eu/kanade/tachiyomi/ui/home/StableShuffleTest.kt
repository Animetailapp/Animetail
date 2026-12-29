package eu.kanade.tachiyomi.ui.home

import eu.kanade.presentation.home.HomeItemData
import eu.kanade.presentation.home.MediaType
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class StableShuffleTest {

    private val items = (1L..50L).map { HomeItemData(id = it, title = "Title $it", mediaType = MediaType.ANIME) }

    @Test
    fun `the same seed keeps the order`() {
        items.shuffledBy(seed = 1) shouldBe items.reversed().shuffledBy(seed = 1)
        items.shuffledBy(seed = 1) shouldNotBe items
        items.shuffledBy(seed = 1) shouldNotBe items.shuffledBy(seed = 2)
    }

    @Test
    fun `an item that leaves doesn't move the others`() {
        val shuffled = items.shuffledBy(seed = 1)

        (items - items[10]).shuffledBy(seed = 1) shouldBe shuffled - items[10]
    }
}
