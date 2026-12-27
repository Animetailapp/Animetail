package mihon.domain.upcoming.manga

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterNumbersTest {

    @Test
    fun `chapters that are all numbered 0 take the number of their names`() {
        assertEquals(
            listOf(257.0, 256.0, 70.0),
            numbersOf("Chapter 257.0" to 0.0, "Chapter 256" to 0.0, "70" to 0.0),
        )
    }

    @Test
    fun `a prologue keeps its 0 when the other chapters are numbered`() {
        assertEquals(listOf(1.0, 0.0), numbersOf("Chapter 1" to 1.0, "Prologue 3" to 0.0))
    }

    private fun numbersOf(vararg chapters: Pair<String, Double>) =
        chapterReleases("Some manga", chapters.map { (name, number) -> NamedChapter(name, number, uploadedAt = 0) })
            .map { it.number }
}
