package eu.kanade.tachiyomi.ui.reader.viewer.pager

import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

sealed interface PagerItem {
    data class Page(val page: ReaderPage) : PagerItem
    data class Transition(val transition: ChapterTransition) : PagerItem
}
