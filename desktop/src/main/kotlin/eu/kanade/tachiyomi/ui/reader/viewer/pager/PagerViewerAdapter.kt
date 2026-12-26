package eu.kanade.tachiyomi.ui.reader.viewer.pager

import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters

class PagerViewerAdapter {

    var items: List<PagerItem> = emptyList()
        private set

    fun setChapters(chapters: ViewerChapters) {
        val result = mutableListOf<PagerItem>()
        chapters.prevChapter?.let {
            result.add(PagerItem.Transition(ChapterTransition.Prev(chapters.currChapter, it)))
        }
        chapters.currChapter.pages.orEmpty().forEach { page ->
            result.add(PagerItem.Page(page))
        }
        chapters.nextChapter?.let {
            result.add(PagerItem.Transition(ChapterTransition.Next(chapters.currChapter, it)))
        }
        items = result
    }
}
