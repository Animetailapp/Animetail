package eu.kanade.tachiyomi.ui.reader.model

import com.animetail.desktop.extensions.ReaderPageData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

open class ReaderPage(
    val index: Int,
    val data: ReaderPageData? = null,
    val url: String = "",
    val imageUrl: String? = null,
) {
    enum class State {
        QUEUE,
        LOAD_PAGE,
        DOWNLOAD_IMAGE,
        READY,
        ERROR,
    }

    private val _status = MutableStateFlow(if (data != null) State.READY else State.QUEUE)
    val statusFlow: StateFlow<State> = _status.asStateFlow()

    var status: State
        get() = _status.value
        set(value) {
            _status.value = value
        }

    var chapter: ReaderChapter? = null
}
