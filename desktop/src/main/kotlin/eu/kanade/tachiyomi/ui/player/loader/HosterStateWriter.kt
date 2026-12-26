package eu.kanade.tachiyomi.ui.player.loader

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pure JVM state writer tracking hoster resolution states matching Android's `HosterStateWriter`.
 */
class HosterStateWriter {
    enum class HosterLoadState { IDLE, LOADING, READY, ERROR }

    private val _states = MutableStateFlow<Map<String, HosterLoadState>>(emptyMap())
    val states: StateFlow<Map<String, HosterLoadState>> = _states.asStateFlow()

    fun setLoading(name: String) = update(name, HosterLoadState.LOADING)
    fun setReady(name: String) = update(name, HosterLoadState.READY)
    fun setError(name: String) = update(name, HosterLoadState.ERROR)

    fun reset() {
        _states.value = emptyMap()
    }

    private fun update(name: String, state: HosterLoadState) {
        _states.update { it + (name to state) }
    }
}
