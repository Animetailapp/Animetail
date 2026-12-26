package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import java.io.File

class ChapterLoader {

    fun createLocalLoader(target: File): PageLoader = when {
        target.isDirectory -> DirectoryPageLoader(target)
        target.extension.equals("epub", ignoreCase = true) -> EpubPageLoader(target)
        else -> ArchivePageLoader(target)
    }

    suspend fun loadChapter(chapter: ReaderChapter, localFile: File?): List<ReaderPage> {
        chapter.state = ReaderChapter.State.Loading
        val loader = if (localFile != null && localFile.exists()) {
            createLocalLoader(localFile)
        } else {
            return emptyList()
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
