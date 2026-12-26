package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonViewer

class WebGpuViewerContinuous(
    val settings: WebGpuLongStripSettings,
    private val delegate: WebtoonViewer = WebtoonViewer(settings.stripSettings),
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
