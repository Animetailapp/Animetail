package eu.kanade.tachiyomi.data.library

import eu.kanade.tachiyomi.data.library.LibraryUpdateError.EntryType
import eu.kanade.tachiyomi.ui.libraryupdateerror.groupUpdateErrors
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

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

    private fun error(id: Long, title: String, message: String = "Timeout", type: EntryType = EntryType.ANIME) =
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
        )
}
