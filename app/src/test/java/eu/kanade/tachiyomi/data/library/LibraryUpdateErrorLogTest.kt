package eu.kanade.tachiyomi.data.library

import eu.kanade.tachiyomi.data.library.LibraryUpdateError.EntryType
import eu.kanade.tachiyomi.ui.libraryupdateerror.ListedEntries
import eu.kanade.tachiyomi.ui.libraryupdateerror.groupUpdateErrors
import eu.kanade.tachiyomi.ui.libraryupdateerror.listedErrors
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

class LibraryUpdateErrorLogTest {

    @Test
    fun `checked entries drop their old error and keep the new one`() {
        val previous = listOf(error(1, "Bocchi"), error(2, "Frieren"), error(3, "Mushishi"))

        val merged = mergeUpdateErrors(
            previous = previous,
            type = EntryType.ANIME,
            checkedIds = setOf(1, 2),
            failures = listOf(error(2, "Frieren", message = "HTTP 503")),
        )

        merged.map { it.entryId to it.message } shouldBe listOf(2L to "HTTP 503", 3L to "Timeout")
    }

    @Test
    fun `an update of one type keeps the other type's errors`() {
        val manga = error(1, "Berserk", type = EntryType.MANGA)

        val merged = mergeUpdateErrors(listOf(manga), EntryType.ANIME, checkedIds = setOf(1), failures = emptyList())

        merged shouldBe listOf(manga)
    }

    @Test
    fun `groups put the most common error first`() {
        val errors = listOf(
            error(1, "A", message = "Cloudflare"),
            error(2, "B", message = "HTTP 404"),
            error(3, "C", message = "HTTP 404"),
        )

        groupUpdateErrors(errors).map { it.message to it.errors.size } shouldBe
            listOf("HTTP 404" to 2, "Cloudflare" to 1)
    }

    private data class Row(val id: Long, val category: Long)

    private val secretCategory = Category(id = 2, name = "Private", order = 2, flags = 0, hidden = false, secret = true)
    private val categories = listOf(
        Category(id = 1, name = "Watching", order = 1, flags = 0, hidden = false),
        secretCategory,
    )

    private fun listed(vararg rows: Row, allCategories: List<Category> = categories) =
        ListedEntries.of(allCategories, rows.toList(), Row::id, Row::category)

    @Test
    fun `a logged error is hidden once its entry is moved to a secret category`() {
        val errors = listOf(error(1, "Frieren"), error(2, "Bocchi"))

        listedErrors(errors, anime = listed(Row(1, 1), Row(2, 1)), manga = listed()) shouldBe errors
        listedErrors(errors, anime = listed(Row(1, 1), Row(2, 2)), manga = listed()).map { it.title } shouldBe
            listOf("Frieren")
    }

    @Test
    fun `a logged error is hidden when its entry is in a secret category and a visible one`() {
        val errors = listOf(error(1, "Frieren"))

        listedErrors(errors, anime = listed(Row(1, 1), Row(1, 2)), manga = listed()) shouldBe emptyList()
    }

    @Test
    fun `a logged error is hidden once its category is made secret`() {
        val errors = listOf(error(1, "Berserk", type = EntryType.MANGA))
        val manga = listed(Row(1, 1), allCategories = listOf(secretCategory.copy(id = 1)))

        listedErrors(errors, anime = listed(Row(1, 1)), manga = manga) shouldBe emptyList()
    }

    @Test
    fun `a season is listed only while its anime is`() {
        val errors = listOf(error(10, "Season 2", parentId = 1))

        listedErrors(errors, anime = listed(Row(1, 1)), manga = listed()) shouldBe errors
        listedErrors(errors, anime = listed(Row(1, 2)), manga = listed()) shouldBe emptyList()
    }

    @Test
    fun `an entry removed from the library is not listed`() {
        listedErrors(listOf(error(1, "Frieren")), anime = listed(), manga = listed()) shouldBe emptyList()
    }

    private fun error(
        id: Long,
        title: String,
        message: String = "Timeout",
        type: EntryType = EntryType.ANIME,
        parentId: Long? = null,
    ) =
        LibraryUpdateError(
            entryId = id,
            type = type,
            title = title,
            sourceId = 1,
            sourceName = "Source",
            thumbnailUrl = null,
            coverLastModified = 0,
            message = message,
            time = 0,
            parentId = parentId,
        )
}
