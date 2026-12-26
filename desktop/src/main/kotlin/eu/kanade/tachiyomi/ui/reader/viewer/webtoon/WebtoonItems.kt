package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

sealed interface WebtoonItem {
    data class Page(val page: ReaderPage) : WebtoonItem
    data class Transition(val transition: ChapterTransition) : WebtoonItem
}
