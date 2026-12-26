package eu.kanade.tachiyomi.data.download.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM base download state model matching Android's `Download`.
 */
abstract class Download {
    enum class State(val value: Int) {
        NOT_DOWNLOADED(0),
        QUEUE(1),
        DOWNLOADING(2),
        DOWNLOADED(3),
        ERROR(4),
    }

    @Volatile
    var status: State = State.NOT_DOWNLOADED
        set(value) {
            field = value
            _statusFlow.value = value
        }

    private val _statusFlow = MutableStateFlow(State.NOT_DOWNLOADED)
    val statusFlow: StateFlow<State> = _statusFlow.asStateFlow()

    @Volatile
    var progress: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            _progressFlow.value = field
        }

    private val _progressFlow = MutableStateFlow(0)
    val progressFlow: StateFlow<Int> = _progressFlow.asStateFlow()

    @Volatile
    var errorMessage: String? = null
}
