package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

sealed interface RefreshResult {
    data object Success : RefreshResult
    data class Error(val message: String?) : RefreshResult
}

interface Tracker {
    val id: Long
    val name: String
    val dependencies: TrackerDependencies
    val client: OkHttpClient
    val supportsReadingDates: Boolean
    val supportsPrivateTracking: Boolean

    fun getLogo(): Int
    fun getLogoColor(): Int
    fun getCompletionStatus(): Long
    fun getScoreList(): List<String>

    suspend fun login(username: String, password: String)
    fun logout()
    suspend fun refreshUser()

    val isLoggedIn: Boolean
    val isLoggedInFlow: Flow<Boolean>
    val isRefreshingFlow: StateFlow<Boolean>
    val refreshResultFlow: SharedFlow<RefreshResult>

    fun getUsername(): String
    fun getPassword(): String
    fun getDisplayUsername(): String
    fun saveDisplayUsername(displayName: String)
    fun saveCredentials(username: String, password: String)

    val animeService: AnimeTracker
        get() = this as AnimeTracker

    val mangaService: MangaTracker
        get() = this as MangaTracker

    suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata?
    suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata?

    fun isAvailableForUse(): Boolean = isLoggedIn
}
