package eu.kanade.tachiyomi.ui.reader.model

import com.animetail.desktop.data.ChapterItem
import eu.kanade.tachiyomi.ui.reader.loader.PageLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ReaderChapter(val chapter: ChapterItem) {

    sealed interface State {
        data object Wait : State
        data object Loading : State
        data class Error(val error: Throwable) : State
        data class Loaded(val pages: List<ReaderPage>) : State
    }

    private val _stateFlow = MutableStateFlow<State>(State.Wait)
    val stateFlow: StateFlow<State> = _stateFlow.asStateFlow()

    var state: State
        get() = _stateFlow.value
        set(value) {
            _stateFlow.value = value
        }

    val pages: List<ReaderPage>?
        get() = (state as? State.Loaded)?.pages

    var pageLoader: PageLoader? = null

    var requestedPage: Int = 0
}
