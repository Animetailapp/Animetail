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
    fun `the 0 a source writes in the name isn't the number`() {
        assertEquals(
            listOf(73.0, 72.5, -1.0, -1.0),
            numbersOf(
                "Chapter 0: Chapter 73" to 0.0,
                "Chapter 0: 72.5" to 0.0,
                "Chapter 0: Triumphant Moment" to 0.0,
                "Chapter 0: The Top 1000 Players" to 0.0,
            ),
        )
    }

    @Test
    fun `the number after the 0 is read from Spanish names too`() {
        assertEquals(
            listOf(54.0, 50.0),
            numbersOf("Chapter 0: Capítulo #54: Kurotsuna Mikuni" to 0.0, "Capítulo #50: El dragón" to 0.0),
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
