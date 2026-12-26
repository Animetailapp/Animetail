package eu.kanade.tachiyomi.ui.player

import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pure JVM player state holder matching Android's `PlayerViewModel`.
 */
class PlayerViewModel {
    data class VideoTrack(
        val id: Int,
        val name: String,
        val language: String? = null,
    )

    data class UiState(
        val animeTitle: String = "",
        val episodeTitle: String = "",
        val isLoading: Boolean = false,
        val paused: Boolean = false,
        val autoPlayEnabled: Boolean = true,
        val currentSpeed: Double = 1.0,
        val videos: List<Video> = emptyList(),
        val selectedVideoIndex: Int = 0,
        val errorMessage: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun setMediaTitles(animeTitle: String, episodeTitle: String) {
        _state.update { it.copy(animeTitle = animeTitle, episodeTitle = episodeTitle) }
    }

    fun setVideos(videos: List<Video>, selectedIndex: Int = 0) {
        _state.update {
            it.copy(
                videos = videos,
                selectedVideoIndex = selectedIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0)),
            )
        }
    }

    fun setPaused(paused: Boolean) = _state.update { it.copy(paused = paused) }
    fun setLoading(loading: Boolean) = _state.update { it.copy(isLoading = loading) }
    fun setSpeed(speed: Double) = _state.update { it.copy(currentSpeed = PlayerUtils.clampSpeed(speed)) }
    fun setAutoPlay(enabled: Boolean) = _state.update { it.copy(autoPlayEnabled = enabled) }
    fun setError(message: String?) = _state.update { it.copy(errorMessage = message) }
}
