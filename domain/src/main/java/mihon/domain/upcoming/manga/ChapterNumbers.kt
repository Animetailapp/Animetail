package mihon.domain.upcoming.manga

import mihon.domain.upcoming.model.Release
import tachiyomi.domain.items.chapter.service.ChapterRecognition

/** A chapter with the [name] and [number] its source gave it. */
data class NamedChapter(val name: String, val number: Double, val uploadedAt: Long)

/**
 * The releases of one manga. Some sources give every chapter the number 0, so it's then read from their names. A manga
 * with any other number keeps its own: there, 0 is a real prologue.
 */
fun chapterReleases(mangaTitle: String, chapters: List<NamedChapter>): List<Release> {
    val isUnnumbered = chapters.all { it.number <= 0 }
    return chapters.map { chapter ->
        val number = if (isUnnumbered) {
            ChapterRecognition.parseChapterNumber(mangaTitle, chapter.name)
        } else {
            chapter.number
        }
        Release(number, chapter.uploadedAt)
    }
}
