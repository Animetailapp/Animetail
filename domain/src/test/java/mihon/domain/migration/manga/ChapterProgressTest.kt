package mihon.domain.migration.manga

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.ChapterUpdate

class ChapterProgressTest {

    @Test
    fun `only the chapters up to the last read one are read when the new source numbers them all 0`() {
        val current = listOf(chapter(1, "Chapter 1", 1.0, read = true), chapter(2, "Chapter 2", 2.0))
        val target = listOf(chapter(11, "Chapter 0: Chapter 1", 0.0), chapter(12, "Chapter 0: Chapter 2", 0.0))

        assertEquals(listOf(11L), readAfterMigrating(current, target))
    }

    @Test
    fun `chapters without any number stay unread`() {
        val current = listOf(chapter(1, "Chapter 1", 1.0, read = true), chapter(2, "Chapter 2", 2.0))
        val target = listOf(chapter(11, "Chapter 0: Dawn", 0.0), chapter(12, "Chapter 0: Dusk", 0.0))

        assertEquals(emptyList<Long>(), readAfterMigrating(current, target))
    }

    @Test
    fun `chapters missing from the old source are read when they come before the last read one`() {
        val current = listOf(chapter(1, "Chapter 3", 3.0, read = true), chapter(2, "Chapter 4", 4.0))
        val target = listOf(chapter(11, "Chapter 2", 2.0), chapter(12, "Chapter 3", 3.0), chapter(13, "Chapter 4", 4.0))

        assertEquals(listOf(11L, 12L), readAfterMigrating(current, target))
    }

    @Test
    fun `a read one-shot stays read`() {
        assertEquals(
            listOf(11L),
            readAfterMigrating(listOf(chapter(1, "Oneshot", 0.0, read = true)), listOf(chapter(11, "Oneshot", 0.0))),
        )
    }

    @Test
    fun `a one-shot is recognized when each source names it its own way`() {
        val current = listOf(chapter(1, "One-shot", -1.0, read = true))

        assertEquals(listOf(11L), readAfterMigrating(current, listOf(chapter(11, "Chapter 0: Oneshot", 0.0))))
        assertEquals(listOf(11L), readAfterMigrating(current, listOf(chapter(11, "Manga", 0.0))))
    }

    @Test
    fun `nothing moves between two unrelated single chapters`() {
        val current = chapter(1, "Chapter 0: Dawn", 0.0, read = true).copy(bookmark = true, lastPageRead = 7)
        val target = listOf(chapter(11, "Chapter 0: Dusk", 0.0))

        assertEquals(emptyList<ChapterUpdate>(), migratedChapterProgress("Manga", listOf(current), "Manga", target))
    }

    @Test
    fun `nothing moves between the one-shots of two unrelated manga`() {
        val current = chapter(1, "One-shot", 0.0, read = true).copy(bookmark = true, lastPageRead = 7)
        val target = listOf(chapter(11, "One-shot", 0.0))

        assertEquals(emptyList<ChapterUpdate>(), migratedChapterProgress("Dawn", listOf(current), "Dusk", target))
    }

    @Test
    fun `the page, bookmark and fetch date move to the same chapter`() {
        val current = chapter(1, "Chapter 2", 2.0).copy(bookmark = true, lastPageRead = 7, dateFetch = 99)
        val target = listOf(chapter(11, "Chapter 0: Chapter 2", 0.0), chapter(12, "Chapter 0: Chapter 3", 0.0))

        val update = migratedChapterProgress("Manga", listOf(current), "Manga", target).first { it.id == 11L }

        assertEquals(listOf(true, 7L, 99L), listOf(update.bookmark, update.lastPageRead, update.dateFetch))
    }

    private fun readAfterMigrating(current: List<Chapter>, target: List<Chapter>) =
        migratedChapterProgress("Manga", current, "Manga", target).filter { it.read == true }.map { it.id }

    private fun chapter(id: Long, name: String, number: Double, read: Boolean = false) =
        Chapter.create().copy(id = id, name = name, chapterNumber = number, read = read)
}
