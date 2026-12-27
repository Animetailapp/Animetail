package mihon.domain.migration.manga

import mihon.domain.upcoming.manga.NamedChapter
import mihon.domain.upcoming.manga.chapterReleases
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.model.ChapterUpdate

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
    // A one-shot is often numbered 0 on both sides, with no number in its name.
    val areOneShots = currentChapters.size == 1 && targetChapters.size == 1
    val current = if (areOneShots) currentChapters.withOwnNumbers() else currentChapters.withNumbers(currentTitle)
    val target = if (areOneShots) targetChapters.withOwnNumbers() else targetChapters.withNumbers(targetTitle)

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

private fun List<Chapter>.withOwnNumbers() = map { it to it.chapterNumber }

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
