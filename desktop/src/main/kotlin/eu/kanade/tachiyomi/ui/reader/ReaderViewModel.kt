package eu.kanade.tachiyomi.ui.reader

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReaderScreenState(
    val entry: MediaEntry,
    val viewerChapters: ViewerChapters? = null,
    val currentPage: Int = 0,
    val menuVisible: Boolean = true,
    val isLoading: Boolean = false,
)

class ReaderViewModel(
    private val appState: DesktopAppState,
    entry: MediaEntry,
    private val allChapters: List<ChapterItem>,
) {
    private val _state = MutableStateFlow(ReaderScreenState(entry = entry))
    val state: StateFlow<ReaderScreenState> = _state.asStateFlow()

    fun openChapter(chapter: ChapterItem) {
        val sorted = allChapters.sortedBy { it.chapterNumber }
        val idx = sorted.indexOfFirst { it.id == chapter.id }
        val curr = ReaderChapter(chapter)
        val prev = sorted.getOrNull(idx - 1)?.let(::ReaderChapter)
        val next = sorted.getOrNull(idx + 1)?.let(::ReaderChapter)
        _state.value = _state.value.copy(
            viewerChapters = ViewerChapters(curr, prev, next),
            currentPage = chapter.lastPageRead.toInt(),
        )
    }

    fun saveProgress(chapterId: Long, pageIndex: Int, read: Boolean) {
        appState.sqlDelight.updateChapterProgress(
            chapterId = chapterId,
            lastPageRead = pageIndex.toLong(),
            read = read,
        )
        _state.value = _state.value.copy(currentPage = pageIndex)
    }

    fun toggleMenu() {
        _state.value = _state.value.copy(menuVisible = !_state.value.menuVisible)
    }
}
