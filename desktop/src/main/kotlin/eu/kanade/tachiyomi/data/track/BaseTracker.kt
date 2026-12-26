package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

abstract class BaseTracker(
    override val id: Long,
    override val name: String,
    override val dependencies: TrackerDependencies,
) : Tracker {
    override val client: OkHttpClient
        get() = dependencies.client

    override val supportsReadingDates: Boolean = true
    override val supportsPrivateTracking: Boolean = false

    private val credentials = mutableMapOf<String, String>()
    private val _isLoggedInFlow = MutableStateFlow(false)
    override val isLoggedInFlow: Flow<Boolean> = _isLoggedInFlow.asStateFlow()

    private val _isRefreshingFlow = MutableStateFlow(false)
    override val isRefreshingFlow: StateFlow<Boolean> = _isRefreshingFlow.asStateFlow()

    private val _refreshResultFlow = MutableSharedFlow<RefreshResult>(extraBufferCapacity = 1)
    override val refreshResultFlow: SharedFlow<RefreshResult> = _refreshResultFlow.asSharedFlow()

    override val isLoggedIn: Boolean
        get() = getUsername().isNotBlank() && getPassword().isNotBlank()

    override fun getUsername(): String = credentials["username"].orEmpty()
    override fun getPassword(): String = credentials["password"].orEmpty()
    override fun getDisplayUsername(): String = credentials["display_username"].orEmpty().ifBlank { getUsername() }

    override fun saveDisplayUsername(displayName: String) {
        credentials["display_username"] = displayName
    }

    override fun saveCredentials(username: String, password: String) {
        credentials["username"] = username
        credentials["password"] = password
        _isLoggedInFlow.value = username.isNotBlank() && password.isNotBlank()
    }

    override fun logout() {
        credentials.clear()
        _isLoggedInFlow.value = false
    }

    protected fun setRefreshing(refreshing: Boolean) {
        _isRefreshingFlow.value = refreshing
    }

    protected fun emitRefreshResult(result: RefreshResult) {
        _refreshResultFlow.tryEmit(result)
    }

    override suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata? = null
    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? = null
}
