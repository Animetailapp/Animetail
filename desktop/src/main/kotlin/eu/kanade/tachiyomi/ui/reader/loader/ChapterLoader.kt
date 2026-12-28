package eu.kanade.tachiyomi.ui.reader.loader

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import java.io.File

class ChapterLoader {

    fun createLocalLoader(target: File): PageLoader = when {
        target.isDirectory -> DirectoryPageLoader(target)
        target.extension.equals("epub", ignoreCase = true) -> EpubPageLoader(target)
        else -> ArchivePageLoader(target)
    }

    /**
     * Resolves a chapter via Android's [DownloadPageLoader] when a downloaded file/folder is
     * present on disk, or falls back to [HttpPageLoader] for online extension chapters.
     */
    suspend fun loadChapter(
        chapter: ReaderChapter,
        localFile: File?,
        entry: MediaEntry? = null,
        extensionManager: ExtensionManager? = null,
    ): List<ReaderPage> {
        chapter.state = ReaderChapter.State.Loading
        val loader: PageLoader = when {
            localFile != null && localFile.exists() -> DownloadPageLoader(localFile)
            entry != null && extensionManager != null -> HttpPageLoader(extensionManager, entry, chapter.chapter)
            else -> return emptyList()
        }
        chapter.pageLoader = loader
        return try {
            val pages = loader.getPages().onEach { it.chapter = chapter }
            chapter.state = ReaderChapter.State.Loaded(pages)
            pages
        } catch (err: Throwable) {
            chapter.state = ReaderChapter.State.Error(err)
            throw err
        }
    }
}
