package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

abstract class PageLoader {

    open var isLocal: Boolean = false

    @Volatile
    var isRecycled: Boolean = false
        private set

    abstract suspend fun getPages(): List<ReaderPage>

    abstract suspend fun loadPage(page: ReaderPage)

    open fun recycle() {
        isRecycled = true
    }

    open fun retryPage(page: ReaderPage) {
        page.status = ReaderPage.State.QUEUE
    }
}
