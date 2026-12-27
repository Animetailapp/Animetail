package mihon.domain.upcoming.manga

import mihon.domain.upcoming.model.Release
import tachiyomi.domain.items.chapter.service.ChapterRecognition

// Some sources write their missing number too, as in "Chapter 0: Chapter 73" or "Chapter 0: A title".
private val MissingNumber = Regex("""^\s*chapter\s+0(\.0)?\s*:\s*""", RegexOption.IGNORE_CASE)
private val LeadingNumber =
    Regex("""^(?:(?:chapter|ch\.?|cap[ií]tulo|cap\.?)\s*)?#?(\d+(?:\.\d+)?)\b""", RegexOption.IGNORE_CASE)
private const val UNKNOWN_NUMBER = -1.0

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
            numberInName(mangaTitle, chapter.name)
        } else {
            chapter.number
        }
        Release(number, chapter.uploadedAt)
    }
}

/** The highest number of the [chapters] of one manga, or `null` when neither the source nor their names give one. */
fun latestChapterNumber(mangaTitle: String, chapters: List<NamedChapter>): Double? =
    chapterReleases(mangaTitle, chapters).maxOfOrNull { it.number }?.takeIf { it >= 0 }

private fun numberInName(mangaTitle: String, name: String): Double {
    val missingNumber = MissingNumber.find(name) ?: return ChapterRecognition.parseChapterNumber(mangaTitle, name)
    // Only a number that opens the rest is the chapter's; any other one belongs to its title.
    val rest = name.substring(missingNumber.range.last + 1)
    return LeadingNumber.find(rest)?.groupValues?.get(1)?.toDouble() ?: UNKNOWN_NUMBER
}
