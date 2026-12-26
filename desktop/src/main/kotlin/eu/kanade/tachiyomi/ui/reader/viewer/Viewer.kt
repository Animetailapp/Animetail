package eu.kanade.tachiyomi.ui.reader.viewer

import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters

interface Viewer {
    fun setChapters(chapters: ViewerChapters)
    fun moveToPage(page: ReaderPage)
    fun destroy()
}
