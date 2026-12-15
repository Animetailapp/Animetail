package eu.kanade.tachiyomi.data.library

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

@OptIn(ExperimentalCoroutinesApi::class)
class UpdatingEntriesTest {

    private val watching = category(id = 1, secret = false)
    private val private = category(id = 2, secret = true)

    private var reported = emptyList<String>()

    @Test
    fun `an entry in a secret category is never named`() = runTest {
        val everReported = mutableSetOf<String>()
        val updating = UpdatingEntries<String>(
            categoriesOf = { title ->
                when (title) {
                    "Secret" -> flowOf(listOf(private))
                    "Secret and watching" -> flowOf(listOf(watching, private))
                    else -> flowOf(listOf(watching))
                }
            },
            report = {
                reported = it
                everReported += it
            },
        )
        val checked = CompletableDeferred<Unit>()

        listOf("Frieren", "Secret", "Secret and watching").forEach { title ->
            launch { updating.during(title) { checked.await() } }
        }
        runCurrent()

        reported shouldBe listOf("Frieren")
        checked.complete(Unit)
        runCurrent()
        reported shouldBe emptyList()
        everReported shouldBe setOf("Frieren")
    }

    @Test
    fun `an entry without categories is named`() = runTest {
        val updating = UpdatingEntries<String>({ flowOf(emptyList()) }, { reported = it })
        val checked = CompletableDeferred<Unit>()

        launch { updating.during("Mushishi") { checked.await() } }
        runCurrent()

        reported shouldBe listOf("Mushishi")
        checked.complete(Unit)
    }

    @Test
    fun `an entry made secret while it is being checked stops being named`() = runTest {
        val categories = MutableStateFlow(listOf(watching))
        val updating = UpdatingEntries<String>({ categories }, { reported = it })
        val checked = CompletableDeferred<Unit>()

        launch { updating.during("Bocchi") { checked.await() } }
        runCurrent()
        reported shouldBe listOf("Bocchi")

        categories.value = listOf(private)
        runCurrent()

        reported shouldBe emptyList()
        checked.complete(Unit)
    }

    private fun category(id: Long, secret: Boolean) =
        Category(id = id, name = "Category $id", order = id, flags = 0, hidden = false, secret = secret)
}
