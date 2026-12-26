package eu.kanade.tachiyomi.ui.reader.viewer.pager

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer

class PagerViewer(
    val config: PagerConfig,
    val tracker: PagerPageTracker = PagerPageTracker(),
) : Viewer {

    var chapters: ViewerChapters? = null
        private set

    override fun setChapters(chapters: ViewerChapters) {
        this.chapters = chapters
        tracker.totalPages = chapters.currChapter.pages?.size ?: 0
        tracker.currentPage = chapters.currChapter.requestedPage.coerceIn(0, (tracker.totalPages - 1).coerceAtLeast(0))
    }

    override fun moveToPage(page: ReaderPage) {
        tracker.currentPage = page.index.coerceIn(0, (tracker.totalPages - 1).coerceAtLeast(0))
    }

    override fun destroy() {
        chapters = null
    }
}
