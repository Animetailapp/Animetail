package eu.kanade.tachiyomi.ui.reader.loader

import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.extensions.ReaderPageData
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import java.io.File

class DirectoryPageLoader(private val directory: File) : PageLoader() {

    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> =
        LocalSources.readLocalChapterPages(directory.absolutePath).map { page ->
            val data = when (page) {
                is LocalMangaPage.FilePage -> ReaderPageData.LocalFile(page.index, page.file)
                is LocalMangaPage.ZipPage -> ReaderPageData.LocalZip(page.index, page.zipFile, page.entryName)
            }
            ReaderPage(index = page.index, data = data)
        }

    override suspend fun loadPage(page: ReaderPage) {
        page.status = if (page.data != null) ReaderPage.State.READY else ReaderPage.State.ERROR
    }
}
