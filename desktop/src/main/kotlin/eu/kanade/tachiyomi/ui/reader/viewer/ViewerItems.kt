package eu.kanade.tachiyomi.ui.reader.viewer

import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

sealed interface ViewerItem {
    data class PageItem(val page: ReaderPage) : ViewerItem
    data class TransitionItem(val transition: ChapterTransition) : ViewerItem
}
