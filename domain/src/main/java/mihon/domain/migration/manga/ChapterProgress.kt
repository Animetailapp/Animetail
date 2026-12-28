package mihon.domain.migration.manga

import mihon.domain.upcoming.manga.NamedChapter
import mihon.domain.upcoming.manga.chapterReleases
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.ChapterUpdate

private val OneShotName = Regex("""\bone[\s-]?shot\b""", RegexOption.IGNORE_CASE)

/**
 * Carries the read state, bookmarks and fetch dates of a manga over to the [targetChapters] of the one replacing it.
 * Chapters are matched by number, and every chapter up to the last read one is marked as read. The ones without a known
 * number are left as they are.
 */
fun migratedChapterProgress(
    currentTitle: String,
    currentChapters: List<Chapter>,
    targetTitle: String,
    targetChapters: List<Chapter>,
): List<ChapterUpdate> {
    val areSameOneShot = isSameOneShot(currentTitle, currentChapters, targetTitle, targetChapters)
    val current = if (areSameOneShot) currentChapters.numberedAlike() else currentChapters.withNumbers(currentTitle)
    val target = if (areSameOneShot) targetChapters.numberedAlike() else targetChapters.withNumbers(targetTitle)

    val lastRead = current.filter { (chapter, _) -> chapter.read }.maxOfOrNull { (_, number) -> number }

    return target.filter { (_, number) -> number >= 0 }.map { (chapter, number) ->
        val previous = current.find { it.second == number }?.first
        ChapterUpdate(chapter.id) {
            if (previous != null) {
                dateFetch = previous.dateFetch
                bookmark = previous.bookmark
                lastPageRead = previous.lastPageRead
            }
            if (previous?.read == true || (lastRead != null && number <= lastRead)) {
                read = true
            }
        }
    }
}

/**
 * A one-shot has no number to match by. Being the only chapter on both sides isn't enough: they need the same name, or,
 * when both only have the name of a one-shot, which any manga can have, the same manga title.
 */
private fun isSameOneShot(
    currentTitle: String,
    currentChapters: List<Chapter>,
    targetTitle: String,
    targetChapters: List<Chapter>,
): Boolean {
    val current = currentChapters.singleOrNull() ?: return false
    val target = targetChapters.singleOrNull() ?: return false
    if (current.isNamedAsOneShot(currentTitle) && target.isNamedAsOneShot(targetTitle)) {
        return currentTitle.isSameNameAs(targetTitle)
    }
    return current.name.isSameNameAs(target.name)
}

private fun Chapter.isNamedAsOneShot(mangaTitle: String) =
    OneShotName.containsMatchIn(name) || name.isSameNameAs(mangaTitle)

private fun String.isSameNameAs(other: String) = trim().equals(other.trim(), ignoreCase = true)

private fun List<Chapter>.numberedAlike() = map { it to 0.0 }

private fun List<Chapter>.withNumbers(mangaTitle: String): List<Pair<Chapter, Double>> =
    zip(
        chapterReleases(
            mangaTitle,
            map {
                NamedChapter(it.name, it.chapterNumber, it.dateUpload)
            },
        ),
    ) { chapter, release ->
        chapter to release.number
    }
