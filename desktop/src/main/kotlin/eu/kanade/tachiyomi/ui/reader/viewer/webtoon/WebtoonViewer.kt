package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer

class WebtoonViewer(
    val settings: SimpleLongStripSettings,
    val tracker: WebtoonPageTracker = WebtoonPageTracker(),
    val adapter: WebtoonAdapter = WebtoonAdapter(),
) : Viewer {

    override fun setChapters(chapters: ViewerChapters) {
        adapter.setChapters(chapters)
        tracker.update(chapters.currChapter.requestedPage, 0)
    }

    override fun moveToPage(page: ReaderPage) {
        tracker.update(page.index, 0)
    }

    override fun destroy() {
        tracker.reset()
    }
}
