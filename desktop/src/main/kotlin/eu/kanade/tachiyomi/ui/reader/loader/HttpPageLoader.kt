package eu.kanade.tachiyomi.ui.reader.loader

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

class HttpPageLoader(
    private val extensionManager: ExtensionManager,
    private val entry: MediaEntry,
    private val chapter: ChapterItem,
) : PageLoader() {

    override suspend fun getPages(): List<ReaderPage> =
        extensionManager.fetchReaderPages(entry, chapter).map { data ->
            ReaderPage(index = data.index, data = data)
        }

    override suspend fun loadPage(page: ReaderPage) {
        page.status = if (page.data != null) ReaderPage.State.READY else ReaderPage.State.ERROR
    }
}
