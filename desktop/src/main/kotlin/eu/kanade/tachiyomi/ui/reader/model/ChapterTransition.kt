package eu.kanade.tachiyomi.ui.reader.model

sealed class ChapterTransition {
    abstract val from: ReaderChapter
    abstract val to: ReaderChapter?

    data class Prev(
        override val from: ReaderChapter,
        override val to: ReaderChapter?,
    ) : ChapterTransition()

    data class Next(
        override val from: ReaderChapter,
        override val to: ReaderChapter?,
    ) : ChapterTransition()
}
