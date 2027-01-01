package eu.kanade.tachiyomi.data.track

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.track.DesktopTracker
import com.animetail.desktop.track.TrackerSearchResult
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

abstract class BaseTracker(
    override val id: Long,
    override val name: String,
    override val dependencies: TrackerDependencies,
) : Tracker,
    AnimeTracker,
    MangaTracker,
    DesktopTracker {

    protected val settingsStore: SettingsStore
        get() = dependencies.settingsStore

    override val client: OkHttpClient
        get() = dependencies.client

    override val supportsReadingDates: Boolean = true
    override val supportsPrivateTracking: Boolean = false

    override val isLoggedInFlow: Flow<Boolean> =
        dependencies.settingsStore.settings
            .map { isLoggedIn }
            .distinctUntilChanged()

    private val _isRefreshingFlow = MutableStateFlow(false)
    override val isRefreshingFlow: StateFlow<Boolean> = _isRefreshingFlow.asStateFlow()

    private val _refreshResultFlow = MutableSharedFlow<RefreshResult>(extraBufferCapacity = 1)
    override val refreshResultFlow: SharedFlow<RefreshResult> = _refreshResultFlow.asSharedFlow()

    override val isLoggedIn: Boolean
        get() = readSecret(settingsStore, id).isNotBlank()

    override fun getLogo(): Int = 0

    override fun getLogoColor(): Int = logoColorFor(id)

    override fun getUsername(): String = username()

    override fun getPassword(): String = readSecret(settingsStore, id)

    override fun getDisplayUsername(): String = username()

    override fun saveDisplayUsername(displayName: String) {
        updateCredentials(settingsStore, id, username = displayName, secret = null)
    }

    override fun saveCredentials(username: String, password: String) {
        updateCredentials(settingsStore, id, username = username, secret = password)
    }

    override suspend fun login(username: String, password: String) {
        saveCredentials(username, password)
    }

    override fun logout() {
        clearCredentials(settingsStore, id)
    }

    override suspend fun refreshUser() {
        setRefreshing(true)
        try {
            emitRefreshResult(RefreshResult.Success)
        } finally {
            setRefreshing(false)
        }
    }

    protected fun setRefreshing(refreshing: Boolean) {
        _isRefreshingFlow.value = refreshing
    }

    protected fun emitRefreshResult(result: RefreshResult) {
        _refreshResultFlow.tryEmit(result)
    }

    // ---- Shared status & score helpers wired to TrackStatus ----

    override fun getCompletionStatus(): Long = 2L

    override fun getWatchingStatus(): Long = 1L

    override fun getRewatchingStatus(): Long = 3L

    override fun getReadingStatus(): Long = 1L

    override fun getRereadingStatus(): Long = 3L

    override fun getStatusListAnime(): List<Long> =
        statusLabels(MediaType.ANIME).map { it.first }

    override fun getStatusForAnime(status: Long): String? =
        statusLabels(MediaType.ANIME).firstOrNull { it.first == status }?.second
            ?: TrackStatus.parseTrackerStatus(id, status)?.let {
                LocaleManager.trOrDefault(it.labelKey, it.labelKey)
            }

    override fun getStatusListManga(): List<Long> =
        statusLabels(MediaType.MANGA).map { it.first }

    override fun getStatusForManga(status: Long): String? =
        statusLabels(MediaType.MANGA).firstOrNull { it.first == status }?.second
            ?: TrackStatus.parseTrackerStatus(id, status)?.let {
                LocaleManager.trOrDefault(it.labelKey, it.labelKey)
            }

    override fun getScoreList(): List<String> = DEFAULT_SCORE_LIST

    override fun displayScore(track: DomainAnimeTrack): String = formatScore(track.score)

    override fun displayScore(track: DomainMangaTrack): String = formatScore(track.score)

    // ---- AnimeTracker ----

    override suspend fun add(track: DomainAnimeTrack): DomainAnimeTrack = update(track, didWatchEpisode = false)

    override suspend fun update(track: DomainAnimeTrack, didWatchEpisode: Boolean): DomainAnimeTrack {
        val status = if (track.status > 0L) track.status else getWatchingStatus()
        val ok = syncProgress(
            mediaType = MediaType.ANIME,
            remoteId = track.remoteId,
            progress = track.lastEpisodeSeen.toInt(),
            status = status,
            score = track.score,
        )
        if (!ok) {
            error("Failed to sync anime track on $name (remoteId=${track.remoteId})")
        }
        return track.copy(status = status)
    }

    override suspend fun bind(track: DomainAnimeTrack, hasSeenEpisodes: Boolean): DomainAnimeTrack =
        if (hasSeenEpisodes) update(track, didWatchEpisode = true) else track

    override suspend fun searchAnime(query: String): List<AnimeTrackSearch> =
        search(MediaType.ANIME, query).map { it.toAnimeTrackSearch() }

    override suspend fun refresh(track: DomainAnimeTrack): DomainAnimeTrack = track

    // ---- MangaTracker ----

    override suspend fun add(track: DomainMangaTrack): DomainMangaTrack = update(track, didReadChapter = false)

    override suspend fun update(track: DomainMangaTrack, didReadChapter: Boolean): DomainMangaTrack {
        val status = if (track.status > 0L) track.status else getReadingStatus()
        val ok = syncProgress(
            mediaType = MediaType.MANGA,
            remoteId = track.remoteId,
            progress = track.lastChapterRead.toInt(),
            status = status,
            score = track.score,
        )
        if (!ok) {
            error("Failed to sync manga track on $name (remoteId=${track.remoteId})")
        }
        return track.copy(status = status)
    }

    override suspend fun bind(track: DomainMangaTrack, hasReadChapters: Boolean): DomainMangaTrack =
        if (hasReadChapters) update(track, didReadChapter = true) else track

    override suspend fun search(query: String): List<MangaTrackSearch> =
        search(MediaType.MANGA, query).map { it.toMangaTrackSearch() }

    override suspend fun refresh(track: DomainMangaTrack): DomainMangaTrack = track

    override suspend fun getMangaMetadata(track: DomainMangaTrack): TrackMangaMetadata? = null
    override suspend fun getAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata? = null

    protected fun buildAuthenticatedClient(interceptor: okhttp3.Interceptor): OkHttpClient =
        client.newBuilder().addInterceptor(interceptor).build()

    companion object {
        private val DEFAULT_SCORE_LIST = listOf("-", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10")
        private val DEFAULT_JSON = Json { ignoreUnknownKeys = true }

        fun defaultDependencies(
            client: OkHttpClient,
            settingsStore: SettingsStore,
            json: Json = DEFAULT_JSON,
        ): TrackerDependencies = TrackerDependencies(
            client = client,
            json = json,
            settingsStore = settingsStore,
        )

        fun standardStatusLabels(mediaType: MediaType): List<Pair<Long, String>> {
            val current = if (mediaType == MediaType.ANIME) {
                LocaleManager.trOrDefault("watching", "Watching")
            } else {
                LocaleManager.trOrDefault("reading", "Reading")
            }
            val plan = if (mediaType == MediaType.ANIME) {
                LocaleManager.trOrDefault("plan_to_watch", "Plan to watch")
            } else {
                LocaleManager.trOrDefault("plan_to_read", "Plan to read")
            }
            return listOf(
                1L to current,
                2L to LocaleManager.trOrDefault("completed", "Completed"),
                3L to LocaleManager.trOrDefault("on_hold", "On hold"),
                4L to LocaleManager.trOrDefault("dropped", "Dropped"),
                5L to plan,
            )
        }

        private fun formatScore(score: Double): String = when {
            score <= 0.0 -> "-"
            score % 1.0 == 0.0 -> score.toInt().toString()
            else -> "%.1f".format(score)
        }

        private fun TrackerSearchResult.toAnimeTrackSearch(): AnimeTrackSearch =
            AnimeTrackSearch.create(trackerId).apply {
                remote_id = this@toAnimeTrackSearch.remoteId
                title = this@toAnimeTrackSearch.title
                cover_url = this@toAnimeTrackSearch.coverUrl.orEmpty()
                total_episodes = this@toAnimeTrackSearch.totalCount
                tracking_url = this@toAnimeTrackSearch.siteUrl
            }

        private fun TrackerSearchResult.toMangaTrackSearch(): MangaTrackSearch =
            MangaTrackSearch.create(trackerId).apply {
                remote_id = this@toMangaTrackSearch.remoteId
                title = this@toMangaTrackSearch.title
                cover_url = this@toMangaTrackSearch.coverUrl.orEmpty()
                total_chapters = this@toMangaTrackSearch.totalCount
                tracking_url = this@toMangaTrackSearch.siteUrl
            }

        fun logoColorFor(trackerId: Long): Int = when (trackerId) {
            TrackerIds.ANILIST -> 0xFF02A9FF.toInt()
            TrackerIds.MY_ANIME_LIST -> 0xFF2E51A2.toInt()
            TrackerIds.KITSU -> 0xFF332532.toInt()
            TrackerIds.SHIKIMORI -> 0xFF282A2F.toInt()
            TrackerIds.BANGUMI -> 0xFFF09199.toInt()
            TrackerIds.KOMGA -> 0xFF005ED3.toInt()
            TrackerIds.MANGA_UPDATES -> 0xFF1A1A1A.toInt()
            TrackerIds.KAVITA -> 0xFF4AC694.toInt()
            TrackerIds.SUWAYOMI -> 0xFF1976D2.toInt()
            TrackerIds.HIKKA -> 0xFF1E1E2E.toInt()
            TrackerIds.COMICK -> 0xFF3B82F6.toInt()
            TrackerIds.MANGA_BAKA -> 0xFFE11D48.toInt()
            TrackerIds.SIMKL -> 0xFF141414.toInt()
            TrackerIds.JELLYFIN -> 0xFF00A4DC.toInt()
            TrackerIds.TMDB -> 0xFF01B4E4.toInt()
            TrackerIds.TRAKT -> 0xFFED1C24.toInt()
            else -> 0xFF455A64.toInt()
        }

        private fun readSecret(settingsStore: SettingsStore, trackerId: Long): String {
            val s = settingsStore.current
            return when (trackerId) {
                TrackerIds.ANILIST -> s.anilistToken
                TrackerIds.MY_ANIME_LIST -> s.malAccessToken
                TrackerIds.KITSU -> s.kitsuToken
                TrackerIds.SHIKIMORI -> s.shikimoriToken
                TrackerIds.BANGUMI -> s.bangumiToken
                TrackerIds.MANGA_UPDATES -> s.mangaUpdatesToken
                TrackerIds.SIMKL -> s.simklToken
                TrackerIds.TRAKT -> s.traktToken
                TrackerIds.HIKKA -> s.hikkaToken
                TrackerIds.TMDB -> s.tmdbApiKey
                TrackerIds.COMICK -> s.comickToken
                TrackerIds.MANGA_BAKA -> s.mangaBakaToken
                TrackerIds.KOMGA -> s.komgaPassword.ifBlank { s.komgaUrl }
                TrackerIds.KAVITA -> s.kavitaApiKey
                TrackerIds.SUWAYOMI -> s.suwayomiPassword.ifBlank { s.suwayomiUrl }
                TrackerIds.JELLYFIN -> s.jellyfinApiKey
                else -> ""
            }
        }

        private fun updateCredentials(
            settingsStore: SettingsStore,
            trackerId: Long,
            username: String?,
            secret: String?,
        ) {
            settingsStore.update { cur ->
                val e = cur.appExtra
                val nextExtra = when (trackerId) {
                    TrackerIds.ANILIST -> e.copy(
                        anilistUsername = username ?: e.anilistUsername,
                        anilistToken = secret ?: e.anilistToken,
                    )

                    TrackerIds.MY_ANIME_LIST -> e.copy(
                        malUsername = username ?: e.malUsername,
                        malAccessToken = secret ?: e.malAccessToken,
                    )

                    TrackerIds.KITSU -> e.copy(
                        kitsuUsername = username ?: e.kitsuUsername,
                        kitsuToken = secret ?: e.kitsuToken,
                    )

                    TrackerIds.SHIKIMORI -> e.copy(
                        shikimoriUsername = username ?: e.shikimoriUsername,
                        shikimoriToken = secret ?: e.shikimoriToken,
                    )

                    TrackerIds.BANGUMI -> e.copy(
                        bangumiUsername = username ?: e.bangumiUsername,
                        bangumiToken = secret ?: e.bangumiToken,
                    )

                    TrackerIds.MANGA_UPDATES -> e.copy(
                        mangaUpdatesUsername = username ?: e.mangaUpdatesUsername,
                        mangaUpdatesToken = secret ?: e.mangaUpdatesToken,
                    )

                    TrackerIds.SIMKL -> e.copy(
                        simklUsername = username ?: e.simklUsername,
                        simklToken = secret ?: e.simklToken,
                    )

                    TrackerIds.TRAKT -> e.copy(
                        traktUsername = username ?: e.traktUsername,
                        traktToken = secret ?: e.traktToken,
                    )

                    TrackerIds.HIKKA -> e.copy(
                        hikkaUsername = username ?: e.hikkaUsername,
                        hikkaToken = secret ?: e.hikkaToken,
                    )

                    TrackerIds.TMDB -> e.copy(
                        tmdbUsername = username ?: e.tmdbUsername,
                        tmdbApiKey = secret ?: e.tmdbApiKey,
                    )

                    TrackerIds.COMICK -> e.copy(
                        comickUsername = username ?: e.comickUsername,
                        comickToken = secret ?: e.comickToken,
                    )

                    TrackerIds.MANGA_BAKA -> e.copy(
                        mangaBakaUsername = username ?: e.mangaBakaUsername,
                        mangaBakaToken = secret ?: e.mangaBakaToken,
                    )

                    TrackerIds.KOMGA -> e.copy(
                        komgaUsername = username ?: e.komgaUsername,
                        komgaUrl = if (secret != null &&
                            (secret.startsWith("http://") || secret.startsWith("https://"))
                        ) {
                            secret
                        } else {
                            e.komgaUrl
                        },
                        komgaPassword = if (secret != null && !secret.startsWith("http://") &&
                            !secret.startsWith("https://")
                        ) {
                            secret
                        } else {
                            e.komgaPassword
                        },
                    )

                    TrackerIds.KAVITA -> e.copy(
                        kavitaUsername = username ?: e.kavitaUsername,
                        kavitaApiKey = secret ?: e.kavitaApiKey,
                    )

                    TrackerIds.SUWAYOMI -> e.copy(
                        suwayomiUsername = username ?: e.suwayomiUsername,
                        suwayomiUrl = if (secret != null &&
                            (secret.startsWith("http://") || secret.startsWith("https://"))
                        ) {
                            secret
                        } else {
                            e.suwayomiUrl
                        },
                        suwayomiPassword = if (secret != null && !secret.startsWith("http://") &&
                            !secret.startsWith("https://")
                        ) {
                            secret
                        } else {
                            e.suwayomiPassword
                        },
                    )

                    TrackerIds.JELLYFIN -> e.copy(
                        jellyfinUsername = username ?: e.jellyfinUsername,
                        jellyfinApiKey = secret ?: e.jellyfinApiKey,
                    )

                    else -> e
                }
                cur.copy(appExtra = nextExtra)
            }
        }

        private fun clearCredentials(settingsStore: SettingsStore, trackerId: Long) {
            settingsStore.update { cur ->
                val e = cur.appExtra
                val nextExtra = when (trackerId) {
                    TrackerIds.ANILIST -> e.copy(anilistToken = "", anilistUsername = "")

                    TrackerIds.MY_ANIME_LIST -> e.copy(malAccessToken = "", malRefreshToken = "", malUsername = "")

                    TrackerIds.KITSU -> e.copy(kitsuToken = "", kitsuUsername = "")

                    TrackerIds.SHIKIMORI -> e.copy(shikimoriToken = "", shikimoriUsername = "")

                    TrackerIds.BANGUMI -> e.copy(bangumiToken = "", bangumiUsername = "")

                    TrackerIds.MANGA_UPDATES -> e.copy(mangaUpdatesToken = "", mangaUpdatesUsername = "")

                    TrackerIds.SIMKL -> e.copy(simklToken = "", simklUsername = "")

                    TrackerIds.TRAKT -> e.copy(traktToken = "", traktUsername = "")

                    TrackerIds.HIKKA -> e.copy(hikkaToken = "", hikkaUsername = "")

                    TrackerIds.TMDB -> e.copy(tmdbApiKey = "", tmdbSessionId = "", tmdbUsername = "")

                    TrackerIds.COMICK -> e.copy(comickToken = "", comickUsername = "")

                    TrackerIds.MANGA_BAKA -> e.copy(mangaBakaToken = "", mangaBakaUsername = "")

                    TrackerIds.KOMGA -> e.copy(komgaUrl = "", komgaUsername = "", komgaPassword = "")

                    TrackerIds.KAVITA -> e.copy(kavitaUrl = "", kavitaApiKey = "", kavitaUsername = "")

                    TrackerIds.SUWAYOMI -> e.copy(suwayomiUrl = "", suwayomiUsername = "", suwayomiPassword = "")

                    TrackerIds.JELLYFIN -> e.copy(
                        jellyfinUrl = "",
                        jellyfinApiKey = "",
                        jellyfinUserId = "",
                        jellyfinUsername = "",
                    )

                    else -> e
                }
                cur.copy(appExtra = nextExtra)
            }
        }
    }
}
