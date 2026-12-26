package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerConfig
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewer

class WebGpuViewer(
    val settings: WebGpuPagedSettings,
    private val delegate: PagerViewer = PagerViewer(
        PagerConfig(
            viewerConfig = eu.kanade.tachiyomi.ui.reader.viewer.ViewerConfig(
                pageTransitions = settings.animateTransitions,
            ),
            invertDoublePage = settings.pagedSettings.invertDoublePage,
        ),
    ),
) : Viewer {

    override fun setChapters(chapters: ViewerChapters) {
        delegate.setChapters(chapters)
    }

    override fun moveToPage(page: ReaderPage) {
        delegate.moveToPage(page)
    }

    override fun destroy() {
        delegate.destroy()
    }
}
