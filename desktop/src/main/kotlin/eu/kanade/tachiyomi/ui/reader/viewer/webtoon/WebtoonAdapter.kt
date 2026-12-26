package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters

class WebtoonAdapter {

    var items: List<WebtoonItem> = emptyList()
        private set

    fun setChapters(chapters: ViewerChapters) {
        val result = mutableListOf<WebtoonItem>()
        chapters.prevChapter?.let {
            result.add(WebtoonItem.Transition(ChapterTransition.Prev(chapters.currChapter, it)))
        }
        chapters.currChapter.pages.orEmpty().forEach { page ->
            result.add(WebtoonItem.Page(page))
        }
        chapters.nextChapter?.let {
            result.add(WebtoonItem.Transition(ChapterTransition.Next(chapters.currChapter, it)))
        }
        items = result
    }
}
