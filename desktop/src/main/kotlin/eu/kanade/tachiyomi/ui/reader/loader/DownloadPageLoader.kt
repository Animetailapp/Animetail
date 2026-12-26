package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import java.io.File

class DownloadPageLoader(private val downloadedTarget: File) : PageLoader() {

    override var isLocal: Boolean = true
    private val delegate: PageLoader = ChapterLoader().createLocalLoader(downloadedTarget)

    override suspend fun getPages(): List<ReaderPage> = delegate.getPages()

    override suspend fun loadPage(page: ReaderPage) {
        delegate.loadPage(page)
    }

    override fun recycle() {
        super.recycle()
        delegate.recycle()
    }
}
