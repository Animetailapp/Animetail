package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.MpvPlayerController
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob
import eu.kanade.tachiyomi.ui.player.cast.CastCodecProbe
import eu.kanade.tachiyomi.ui.player.cast.CastMediaBuilder
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.items.episode.segment.repository.EpisodeSegmentRepository

/**
 * Pure JVM player state holder matching Android's `PlayerViewModel`, wired with `AppGraph` dependencies.
 */
class PlayerViewModel(
    val playerPreferences: PlayerPreferences? = null,
    val audioPreferences: AudioPreferences? = null,
    val subtitlePreferences: SubtitlePreferences? = null,
    val decoderPreferences: DecoderPreferences? = null,
    val gesturePreferences: GesturePreferences? = null,
    val castSubtitlePreferences: CastSubtitlePreferences? = null,
    private val episodeRepository: EpisodeRepository? = null,
    private val episodeSegmentRepository: EpisodeSegmentRepository? = null,
    private val getCustomButtons: GetCustomButtons? = null,
    var mpvController: MpvPlayerController? = null,
    val castManager: CastManager? = null,
    val torrentStreamService: TorrentStreamService? = null,
    val opDetectJob: OpeningEndingDetectionJob? = null,
) {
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

    private val _state = MutableStateFlow(
        UiState(
            autoPlayEnabled = playerPreferences?.autoplayEnabled()?.get() ?: true,
            currentSpeed = PlayerUtils.clampSpeed((playerPreferences?.playerSpeed()?.get() ?: 1.0f).toDouble()),
        ),
    )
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
    fun setSpeed(speed: Double) {
        val clamped = PlayerUtils.clampSpeed(speed)
        _state.update { it.copy(currentSpeed = clamped) }
        playerPreferences?.playerSpeed()?.set(clamped.toFloat())
    }

    fun setAutoPlay(enabled: Boolean) {
        _state.update { it.copy(autoPlayEnabled = enabled) }
        playerPreferences?.autoplayEnabled()?.set(enabled)
    }

    fun setError(message: String?) = _state.update { it.copy(errorMessage = message) }

    suspend fun loadEpisodesForAnime(animeId: Long): List<Episode> =
        episodeRepository?.getEpisodeByAnimeId(animeId).orEmpty()

    suspend fun loadEpisodeSegments(episodeId: Long, fileSize: Long? = null): List<EpisodeSegment> {
        val persisted = episodeSegmentRepository?.getByEpisodeId(episodeId).orEmpty()
        if (persisted.isNotEmpty()) return persisted
        return opDetectJob?.getSegments(episodeId, fileSize).orEmpty()
    }

    suspend fun loadCustomButtons(): List<CustomButton> =
        getCustomButtons?.getAll().orEmpty()

    fun prepareForCast(videos: List<Video>, skipAv1: Boolean = true): List<Video> =
        CastCodecProbe.filterCastable(videos, skipAv1)

    fun buildCastItem(
        id: String,
        title: String,
        subtitle: String,
        video: Video,
        episodeId: Long = 0L,
        entryId: Long = 0L,
        coverUrl: String? = null,
    ): CastQueueItem = CastMediaBuilder.buildQueueItem(
        id = id,
        title = title,
        subtitle = subtitle,
        streamUrl = video.videoUrl,
        episodeId = episodeId,
        entryId = entryId,
        coverUrl = coverUrl,
        video = video,
    )

    suspend fun resolveTorrentIfNeeded(config: TorrentServerConfig, video: Video): Result<Video> {
        val service = torrentStreamService ?: return Result.success(video)
        return if (TorrentStreamService.isTorrentUrl(video.videoUrl)) {
            service.resolveVideo(config, video)
        } else {
            Result.success(video)
        }
    }

    fun buildExternalCommand(
        playerExecutable: String,
        streamUrl: String,
        title: String? = null,
        headers: Map<String, String> = emptyMap(),
        startSeconds: Long = 0L,
    ): List<String> = ExternalIntents.buildCommand(playerExecutable, streamUrl, title, headers, startSeconds)
}
