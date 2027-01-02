/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Code is a mix between PlayerViewModel from mpvKt and the former
 * PlayerViewModel from Aniyomi.
 */
package eu.kanade.tachiyomi.ui.player

import android.app.Application
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import animetail.feature.mpvfiles.MpvConfig
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.entries.anime.interactor.GetAnimeAudioLanguage
import eu.kanade.domain.entries.anime.interactor.SetAnimeAudioLanguage
import eu.kanade.domain.entries.anime.interactor.SetAnimeViewerFlags
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.track.anime.interactor.TrackEpisode
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonFetchState
import eu.kanade.presentation.more.settings.screen.player.custombutton.getButtons
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SerializableHoster.Companion.toHosterList
import eu.kanade.tachiyomi.animesource.model.ThumbnailInfo
import eu.kanade.tachiyomi.animesource.model.TileInfo
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.connections.discord.log.DiscordActivityLog
import eu.kanade.tachiyomi.data.database.models.anime.Episode
import eu.kanade.tachiyomi.data.database.models.anime.EpisodeImpl
import eu.kanade.tachiyomi.data.database.models.anime.isRecognizedNumber
import eu.kanade.tachiyomi.data.database.models.anime.toDomainEpisode
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.anime.model.episodeProgress
import eu.kanade.tachiyomi.data.download.anime.videoLabel
import eu.kanade.tachiyomi.data.fallback.CrossSourceFallback
import eu.kanade.tachiyomi.data.saver.Image
import eu.kanade.tachiyomi.data.saver.ImageSaver
import eu.kanade.tachiyomi.data.saver.Location
import eu.kanade.tachiyomi.data.subtitle.EpisodeSubtitles
import eu.kanade.tachiyomi.data.subtitle.OnlineSubtitles
import eu.kanade.tachiyomi.data.subtitle.StoredSubtitle
import eu.kanade.tachiyomi.data.subtitle.SubtitleException
import eu.kanade.tachiyomi.data.subtitle.SubtitleQuery
import eu.kanade.tachiyomi.data.subtitle.SubtitleResult
import eu.kanade.tachiyomi.data.subtitle.SubtitleSearch
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.EpisodeProgressWrites
import eu.kanade.tachiyomi.ui.player.controls.LIVE_SEEK_INTERVAL_MS
import eu.kanade.tachiyomi.ui.player.controls.VideoZoom
import eu.kanade.tachiyomi.ui.player.controls.components.IndexedSegment
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.OnlineSubtitlesState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PriorityChoice
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.VideoDownloadState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.getChangedAt
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.FreshLinkLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.loader.HosterStateWriter
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideo
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideoStore
import eu.kanade.tachiyomi.ui.player.loader.NextEpisodePreloader
import eu.kanade.tachiyomi.ui.player.loader.PendingHosters
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracks
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracksStore
import eu.kanade.tachiyomi.ui.player.loader.canOpen
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamSource
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.utils.AniSkipApi
import eu.kanade.tachiyomi.ui.player.utils.AudioLanguageTarget
import eu.kanade.tachiyomi.ui.player.utils.ChapterSkipMode
import eu.kanade.tachiyomi.ui.player.utils.ChapterSkipPlanner
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.getStringRes
import eu.kanade.tachiyomi.ui.player.utils.EpisodeCompletionTracker
import eu.kanade.tachiyomi.ui.player.utils.EpisodeProgressSaver
import eu.kanade.tachiyomi.ui.player.utils.FallbackSearch
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import eu.kanade.tachiyomi.ui.player.utils.PlaybackEarlyEndDetector
import eu.kanade.tachiyomi.ui.player.utils.PlaybackStallDetector
import eu.kanade.tachiyomi.ui.player.utils.RememberedTrack
import eu.kanade.tachiyomi.ui.player.utils.StartSeekPrecision
import eu.kanade.tachiyomi.ui.player.utils.SubtitlesForAudio
import eu.kanade.tachiyomi.ui.player.utils.TrackSelect
import eu.kanade.tachiyomi.ui.player.utils.VerticalVideoMemory
import eu.kanade.tachiyomi.ui.player.utils.applyVideoAspect
import eu.kanade.tachiyomi.ui.reader.SaveImageNotifier
import eu.kanade.tachiyomi.util.editBackground
import eu.kanade.tachiyomi.util.editCover
import eu.kanade.tachiyomi.util.editThumbnail
import eu.kanade.tachiyomi.util.lang.byteSize
import eu.kanade.tachiyomi.util.lang.takeBytes
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.storage.cacheImageDir
import eu.kanade.tachiyomi.util.system.toast
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.interactor.UpsertAnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.items.episode.interactor.UpdateEpisode
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.source.local.image.anime.LocalAnimeBackgroundManager
import tachiyomi.source.local.image.anime.LocalAnimeCoverManager
import tachiyomi.source.local.image.anime.LocalEpisodeThumbnailManager
import java.io.File
import java.io.InputStream
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ceil
import kotlin.time.Duration.Companion.seconds
private const val NETWORK_STREAM_ANIME_ID = Long.MIN_VALUE + 101
private const val NETWORK_STREAM_EPISODE_ID = Long.MIN_VALUE + 102

// Hosters extracted at once: the one about to play plus one backup for a quick fallback.
private const val EXTRACTION_PERMITS = 2

// Video index of a remembered video, resolved by title once its hoster is loaded.
private const val REMEMBERED_VIDEO = -2

private const val HOLD_SPEED = 2f

// mpv only gives a track its id once it is loaded
private const val NOT_LOADED_TRACK_ID = -2

// Leaves several minutes of a regular episode to get the next one ready.
private const val PRELOAD_NEXT_EPISODE_PROGRESS = 0.75

// A video with no playback progress for this long counts as failed.
private const val STALL_TIMEOUT_SECONDS = 30

@AssistedInject
class PlayerViewModel(
    @Assisted private val savedState: SavedStateHandle,
    private val context: Context,
    private val sourceManager: AnimeSourceManager,
    private val downloadManager: AnimeDownloadManager,
    private val imageSaver: ImageSaver,
    private val downloadPreferences: DownloadPreferences,
    private val trackPreferences: TrackPreferences,
    private val trackEpisode: TrackEpisode,
    private val getAnime: GetAnime,
    private val getNextEpisodes: GetNextEpisodes,
    private val playerPlaylist: PlayerPlaylist,
    private val getAnimeCategories: GetAnimeCategories,
    private val getTracks: GetAnimeTracks,
    private val upsertHistory: UpsertAnimeHistory,
    private val updateEpisode: UpdateEpisode,
    private val setAnimeViewerFlags: SetAnimeViewerFlags,
    private val getAnimeAudioLanguage: GetAnimeAudioLanguage,
    private val setAnimeAudioLanguage: SetAnimeAudioLanguage,
    internal val playerPreferences: PlayerPreferences,
    internal val gesturePreferences: GesturePreferences,
    private val basePreferences: BasePreferences,
    private val getCustomButtons: GetCustomButtons,
    private val trackSelect: TrackSelect,
    private val getIncognitoState: GetAnimeIncognitoState,
    private val libraryPreferences: LibraryPreferences,
    uiPreferences: UiPreferences,
    private val updateAnime: UpdateAnime,
    private val coverCache: AnimeCoverCache,
    private val backgroundCache: AnimeBackgroundCache,
    private val localAnimeCoverManager: LocalAnimeCoverManager,
    private val localAnimeBackgroundManager: LocalAnimeBackgroundManager,
    private val localEpisodeThumbnailManager: LocalEpisodeThumbnailManager,
    private val trackerManager: TrackerManager,
    private val json: Json,
    private val discordActivityLog: DiscordActivityLog,
    private val onlineSubtitles: OnlineSubtitles,
    private val episodeSubtitles: EpisodeSubtitles,
    private val crossSourceFallback: CrossSourceFallback,
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(PlayerViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): PlayerViewModel {
            return create(extras.createSavedStateHandle())
        }

        fun create(@Assisted savedState: SavedStateHandle): PlayerViewModel
    }

    val cachePath: String = context.cacheDir.path

    val mpv = MPV(context.applicationContext) {
        val mpvDir = context.filesDir.resolve(PlayerActivity.MPV_DIR)
        val fontsDir = mpvDir.resolve(MpvConfig.MPV_FONTS_DIR)
        MpvConfig.setupFontsConf(context.applicationContext)
        it.setOptionString("config", "yes")
        it.setOptionString("config-dir", mpvDir.toString())
        it.setOptionString("sub-fonts-dir", fontsDir.toString())
        it.setOptionString("osd-fonts-dir", fontsDir.toString())
        it.setOptionString("gpu-shader-cache-dir", cachePath)
        it.setOptionString("icc-cache-dir", cachePath)
        it.setOptionString("keep-open", "yes")
    }

    internal val videoZoom = VideoZoom(mpv)

    // Playback opened through the video cache proxy; if it fails, it's retried once without it. Kept
    // here so a recreated activity still knows which playback to retry.
    @Volatile
    var videoCachePlaybackId = -1

    /** Whether a player view has set up [mpv]; a recreated activity only attaches to it. */
    var isMpvSetUp = false

    private val eventChannel = Channel<Event>(Channel.UNLIMITED)
    val eventFlow = eventChannel.receiveAsFlow()

    private val trackChoiceWrites = Channel<() -> Unit>(Channel.UNLIMITED).also { writes ->
        ProcessLifecycleOwner.get().lifecycleScope.launchIO { for (write in writes) write() }
    }

    private val audioManager by lazy { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private val _currentPlaylist = MutableStateFlow<List<Episode>>(emptyList())
    val currentPlaylist = _currentPlaylist.asStateFlow()

    private val _isStopped = MutableStateFlow(false)
    val isStopped = _isStopped.asStateFlow()

    private val _hasPreviousEpisode = MutableStateFlow(false)
    val hasPreviousEpisode = _hasPreviousEpisode.asStateFlow()

    private val _hasNextEpisode = MutableStateFlow(false)
    val hasNextEpisode = _hasNextEpisode.asStateFlow()

    private val _currentEpisode = MutableStateFlow<Episode?>(null)
    val currentEpisode = _currentEpisode.asStateFlow()

    private val _currentAnime = MutableStateFlow<Anime?>(null)
    val currentAnime = _currentAnime.asStateFlow()

    /** The current anime's audio language; null until it is resolved, or for network streams. */
    @Volatile
    var audioTarget: AudioLanguageTarget? = null
        private set

    private val _currentSource = MutableStateFlow<AnimeSource?>(null)
    val currentSource = _currentSource.asStateFlow()

    private val _isEpisodeOnline = MutableStateFlow(false)
    val isEpisodeOnline = _isEpisodeOnline.asStateFlow()

    private val _isLoadingEpisode = MutableStateFlow(false)
    val isLoadingEpisode = _isLoadingEpisode.asStateFlow()

    private val _currentDecoder = MutableStateFlow(getDecoderFromValue(mpv.getPropertyString("hwdec") ?: ""))
    val currentDecoder = _currentDecoder.asStateFlow()

    val mediaTitle = MutableStateFlow("")
    val animeTitle = MutableStateFlow("")

    val isLoading = MutableStateFlow(true)
    val playbackSpeed = MutableStateFlow(playerPreferences.playerSpeed().get())
    private var speedBeforeHold: Float? = null
    val isHoldingSpeed: Boolean
        get() = speedBeforeHold != null

    private val _subtitleTracks = MutableStateFlow<List<VideoTrack>>(emptyList())
    val subtitleTracks = _subtitleTracks.asStateFlow()
    private val _selectedSubtitles = MutableStateFlow(Pair(-1, -1))
    val selectedSubtitles = _selectedSubtitles.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<VideoTrack>>(emptyList())
    val audioTracks = _audioTracks.asStateFlow()
    private val _selectedAudio = MutableStateFlow(-1)
    val selectedAudio = _selectedAudio.asStateFlow()

    val isLoadingTracks = MutableStateFlow(true)
    val isCasting = MutableStateFlow(false)

    /** Drives the cast receiver; while casting, the playback controls go here instead of to mpv. */
    interface CastRemote {
        fun play()
        fun pause()
        fun seekTo(positionSeconds: Double)
        fun seekBy(offsetSeconds: Int)

        /** Turns the receiver up or down by [delta] of its full volume. */
        fun stepVolume(delta: Float)
    }

    var castRemote: CastRemote? = null

    private val activeCastRemote: CastRemote? get() = castRemote?.takeIf { isCasting.value }

    /** Mirrors the receiver's play state so the play/pause button shows what the TV is doing. */
    fun onCastPlayingChanged(playing: Boolean) {
        _paused.update { !playing }
    }

    /**
     * Hands playback back to the phone. The local player was held paused while casting and the
     * button mirrored the receiver, so it stays paused at the receiver's position and the button
     * shows that, instead of claiming to play over a paused player.
     */
    fun onCastEnded() = pause()

    private val _hosterList = MutableStateFlow<List<Hoster>>(emptyList())
    val hosterList = _hosterList.asStateFlow()
    private val _isLoadingHosters = MutableStateFlow(true)
    val isLoadingHosters = _isLoadingHosters.asStateFlow()
    private val _hosterState = MutableStateFlow<List<HosterState>>(emptyList())
    val hosterState = _hosterState.asStateFlow()
    private val hosterStateWriter = HosterStateWriter(hosterList, _hosterState)
    private val freshLinkLoader = FreshLinkLoader(_hosterList, hosterStateWriter) { currentEpisode.value?.id }
    private val _hosterExpandedList = MutableStateFlow<List<Boolean>>(emptyList())
    val hosterExpandedList = _hosterExpandedList.asStateFlow()
    private val _selectedHosterVideoIndex = MutableStateFlow(Pair(-1, -1))
    val selectedHosterVideoIndex = _selectedHosterVideoIndex.asStateFlow()
    private val _currentVideo = MutableStateFlow<Video?>(null)
    val currentVideo = _currentVideo.asStateFlow()

    val videoDownload = combine(currentEpisode, downloadManager.queueState) { episode, queue ->
        queue.find { it.episode.id == episode?.id }
    }
        .flatMapLatest { download ->
            if (download == null) return@flatMapLatest flowOf(null)
            combine(download.statusFlow, download.progressFlow, download.conversionFlow) { status, _, _ ->
                VideoDownloadState(download.video?.videoTitle, status, download.episodeProgress)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _chapters = MutableStateFlow<List<IndexedSegment>>(emptyList())
    val chapters = _chapters.asStateFlow()
    private val _currentChapter = MutableStateFlow<IndexedSegment?>(null)
    val currentChapter = _currentChapter.asStateFlow()
    private val _skipIntroText = MutableStateFlow<String?>(null)
    val skipIntroText = _skipIntroText.asStateFlow()

    private val _pos = MutableStateFlow(0f)
    val pos = _pos.asStateFlow()

    private var castProgressJob: Job? = null
    private val _seekPosition = MutableStateFlow(0f)
    val seekPosition = _seekPosition.asStateFlow()

    private val _isSeeking = MutableStateFlow(false)
    val isSeeking = _isSeeking.asStateFlow()

    private val _thumbnailImage = MutableStateFlow<ImageBitmap?>(null)
    val thumbnailImage = _thumbnailImage.asStateFlow()

    private val thumbnailInfo = MutableStateFlow<ThumbnailInfo?>(null)
    private val thumbnailTileCache =
        object : LinkedHashMap<Int, Bitmap>(4, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Bitmap>?) = size > 3
        }
    private var thumbnailFetchJob: Job? = null

    val duration = MutableStateFlow(0f)

    private val _readAhead = MutableStateFlow(0f)
    val readAhead = _readAhead.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused = _paused.asStateFlow()

    // False because the video shouldn't start paused
    private val _pausedState = MutableStateFlow<Boolean?>(false)
    val pausedState = _pausedState.asStateFlow()

    private val _controlsShown = MutableStateFlow(!playerPreferences.hideControls().get())
    val controlsShown = _controlsShown.asStateFlow()
    private val _seekBarShown = MutableStateFlow(!playerPreferences.hideControls().get())
    val seekBarShown = _seekBarShown.asStateFlow()
    private val _areControlsLocked = MutableStateFlow(false)
    val areControlsLocked = _areControlsLocked.asStateFlow()

    val playerUpdate = MutableStateFlow<PlayerUpdates>(PlayerUpdates.None)
    val isBrightnessSliderShown = MutableStateFlow(false)
    val isVolumeSliderShown = MutableStateFlow(false)
    val isSpeedSliderShown = MutableStateFlow(false)
    val currentBrightness = MutableStateFlow(
        runCatching {
            Settings.System.getFloat(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                .normalize(0f, 255f, 0f, 1f)
        }.getOrElse { 0f },
    )
    val currentVolume = MutableStateFlow(
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).getStreamVolume(AudioManager.STREAM_MUSIC),
    )
    val currentMPVVolume = MutableStateFlow(mpv.getPropertyInt("volume") ?: 100)
    var volumeBoostCap: Int = (mpv.getPropertyInt("volume-max") ?: 100) - 100

    // Pair(startingPosition, seekAmount)
    val gestureSeekAmount = MutableStateFlow<Pair<Int, Int>?>(null)

    @Volatile
    private var isPreviewingSeekBar = false
    private var resumeAfterSeekBarPreview = false
    private var lastSeekBarPreviewAt = 0L

    /** Whether a finger is moving through the video, by swiping or with the seek bar. */
    private val isPreviewingVideo: Boolean
        get() = gestureSeekAmount.value != null || isPreviewingSeekBar

    val sheetShown = MutableStateFlow(Sheets.None)
    val panelShown = MutableStateFlow(Panels.None)
    val dialogShown = MutableStateFlow<Dialogs>(Dialogs.None)

    private val _dismissSheet = MutableStateFlow(false)
    val dismissSheet = _dismissSheet.asStateFlow()

    private val _seekText = MutableStateFlow<String?>(null)
    val seekText = _seekText.asStateFlow()
    private val _doubleTapSeekAmount = MutableStateFlow(0)
    val doubleTapSeekAmount = _doubleTapSeekAmount.asStateFlow()
    private val _isSeekingForwards = MutableStateFlow(false)
    val isSeekingForwards = _isSeekingForwards.asStateFlow()

    private var timerJob: Job? = null
    private val _remainingTime = MutableStateFlow(0)
    val remainingTime = _remainingTime.asStateFlow()

    private val _customButtons = MutableStateFlow<CustomButtonFetchState>(CustomButtonFetchState.Loading)
    val customButtons = _customButtons.asStateFlow()

    private val _primaryButtonTitle = MutableStateFlow("")
    val primaryButtonTitle = _primaryButtonTitle.asStateFlow()

    private val _primaryButton = MutableStateFlow<CustomButton?>(null)
    val primaryButton = _primaryButton.asStateFlow()

    private fun setCustomButtons(buttons: List<CustomButton>) {
        _customButtons.update { _ -> CustomButtonFetchState.Success(buttons.toImmutableList()) }
        buttons.firstOrNull { it.isFavorite }?.let {
            _primaryButton.update { _ -> it }
            // If the button text is not empty, it has been set by a lua script in which
            // case we don't want to override it
            if (_primaryButtonTitle.value.isEmpty()) {
                setPrimaryCustomButtonTitle(it)
            }
        }
    }

    /**
     * Starts a sleep timer/cancels the current timer if [seconds] is less than 1.
     */
    fun startTimer(seconds: Int) {
        timerJob?.cancel()
        _remainingTime.value = seconds
        if (seconds < 1) return
        timerJob = viewModelScope.launch {
            for (time in seconds downTo 0) {
                _remainingTime.value = time
                delay(1000)
            }
            pause()
            withUIContext { context.toast(AYMR.strings.toast_sleep_timer_ended) }
        }
    }

    fun isEpisodeOnline(): Boolean? {
        val anime = currentAnime.value ?: return null
        val episode = currentEpisode.value ?: return null
        val source = currentSource.value ?: return null
        return source is AnimeHttpSource &&
            !EpisodeLoader.isDownload(
                context,
                episode.toDomainEpisode()!!,
                anime,
            )
    }

    fun updateIsLoadingEpisode(value: Boolean) {
        _isLoadingEpisode.update { _ -> value }
    }

    private fun updateEpisodeList(anime: Anime) {
        val episodes = runBlocking {
            playerPlaylist.episodes(anime, episodeId, queuedIds = playbackQueue.map { (_, id) -> id })
        }
        _currentPlaylist.update { _ -> episodes }
    }

    fun getDecoder() {
        _currentDecoder.update { getDecoderFromValue(mpv.getPropertyString("hwdec-current") ?: "") }
    }

    fun updateDecoder(decoder: Decoder) {
        mpv.setPropertyString("hwdec", decoder.value)
    }

    val getTrackLanguage: (Int) -> String = {
        if (it != -1) {
            mpv.getPropertyString("track-list/$it/lang") ?: ""
        } else {
            context.stringResource(MR.strings.off)
        }
    }
    val getTrackTitle: (Int) -> String = {
        if (it != -1) {
            mpv.getPropertyString("track-list/$it/title") ?: ""
        } else {
            context.stringResource(MR.strings.off)
        }
    }
    val getTrackMPVId: (Int) -> Int = {
        if (it != -1) {
            mpv.getPropertyInt("track-list/$it/id") ?: -1
        } else {
            -1
        }
    }
    val getTrackType: (Int) -> String? = {
        mpv.getPropertyString("track-list/$it/type")
    }

    private var trackLoadingJob: Job? = null
    fun loadTracks() {
        trackLoadingJob?.cancel()
        trackLoadingJob = viewModelScope.launch {
            if (!populateTracks()) return@launch

            if (!isLoadingTracks.value) {
                onFinishLoadingTracks()
            }
        }
    }

    private fun populateTracks(): Boolean {
        val possibleTrackTypes = listOf("audio", "sub")
        val subTracks = mutableListOf<VideoTrack>()
        val audioTracks = mutableListOf(
            VideoTrack(-1, context.stringResource(MR.strings.off), null),
        )
        try {
            val tracksCount = mpv.getPropertyInt("track-list/count") ?: 0
            for (i in 0..<tracksCount) {
                val type = getTrackType(i)
                if (!possibleTrackTypes.contains(type) || type == null) continue
                when (type) {
                    "sub" -> subTracks.add(VideoTrack(getTrackMPVId(i), getTrackTitle(i), getTrackLanguage(i)))
                    "audio" -> audioTracks.add(VideoTrack(getTrackMPVId(i), getTrackTitle(i), getTrackLanguage(i)))
                    else -> error("Unrecognized track type")
                }
            }
        } catch (e: NullPointerException) {
            logcat(LogPriority.ERROR) { "Couldn't load tracks, probably cause mpv was destroyed" }
            return false
        }
        _subtitleTracks.update { subTracks }
        _audioTracks.update { audioTracks }
        return true
    }

    /**
     * When all subtitle/audio tracks are loaded, select the preferred one based on preferences,
     * or select the first one in the list if trackSelect fails.
     */
    fun onFinishLoadingTracks() {
        if (!populateTracks()) return

        val remembered = rememberedTracks()
        if (remembered.subtitle?.off == true && subtitleTracks.value.isNotEmpty()) {
            mpv.setPropertyBoolean("sid", false)
            mpv.setPropertyBoolean("secondary-sid", false)
            updateSubtitle(-1, -1)
        } else {
            val preferredSubtitle = onlineSubtitleTrack().takeIf { onlineSubtitle?.isPicked == true }
                ?: initialSubtitle(subtitleTracks.value)
            preferredSubtitle?.let {
                if (mpv.getPropertyInt("sid") != it.id) {
                    mpv.setPropertyInt("sid", it.id)
                } else {
                    updateSubtitle(it.id, selectedSubtitles.value.second)
                }
                mpv.setPropertyBoolean("secondary-sid", false)
            }
        }

        // The audio set for this anime or its show, if any, comes first through audioTarget
        val rememberedAudio = remembered.audio
            ?.takeIf { audioTarget?.setForAnime != true }
            ?.findIn(audioTracks.value.filter { it.id != -1 })
        val preferredAudio = rememberedAudio ?: trackSelect.getPreferredTrackIndex(
            audioTracks.value,
            subtitle = false,
            audioLanguages = audioTarget?.languages,
        )
        (preferredAudio ?: audioTracks.value.getOrNull(1))?.let {
            if (mpv.getPropertyInt("aid") != it.id) {
                mpv.setPropertyInt("aid", it.id)
            } else {
                updateAudio(it.id)
            }
            followAudioWithSubtitles(it.id)
        }

        isLoadingTracks.update { _ -> true }
        updateIsLoadingEpisode(false)
        setPausedState()
    }

    private fun initialSubtitle(tracks: List<VideoTrack>): VideoTrack? = trackSelect.getInitialSubtitle(
        tracks = tracks,
        remembered = rememberedTracks().subtitle,
        completeFirst = playerPreferences.rememberTrackChoices().get(),
    )

    /**
     * Which of the [external] subtitles the video will start with, the only ones it has to wait for. Null when it
     * starts with subtitles of its own or without any.
     */
    fun externalSubtitleToStartWith(external: List<Track>): Track? {
        if (!populateTracks()) return null
        val listed = external.map { VideoTrack(id = NOT_LOADED_TRACK_ID, name = it.lang, language = null) }
        val chosen = initialSubtitle(subtitleTracks.value + listed)
        return external.getOrNull(listed.indexOfFirst { it === chosen })
    }

    /**
     * Called when the subtitles that weren't waited for are loaded. They may include the ones made for the audio
     * track, or be the only ones if those the video had to start with failed.
     *
     * @param startSubtitle the ones selected before loading these; a different selection now is the user's.
     */
    fun onRemainingSubtitlesLoaded(startSubtitle: Int?) {
        if (mpv.getPropertyInt("sid") != startSubtitle || !populateTracks()) return
        if (startSubtitle == null) initialSubtitle(subtitleTracks.value)?.let { mpv.setPropertyInt("sid", it.id) }
        followAudioWithSubtitles(selectedAudio.value)
    }

    @Immutable
    data class VideoTrack(
        val id: Int,
        val name: String,
        val language: String?,
    )

    fun loadChapters() {
        val chapters = mutableListOf<IndexedSegment>()
        val count = mpv.getPropertyInt("chapter-list/count") ?: 0
        for (i in 0 until count) {
            val title = mpv.getPropertyString("chapter-list/$i/title") ?: ""
            val time = mpv.getPropertyInt("chapter-list/$i/time") ?: 0
            chapters.add(
                IndexedSegment(
                    name = title,
                    start = time.toFloat(),
                    index = 0,
                ),
            )
        }
        updateChapters(chapters.sortedBy { it.start })
    }

    fun updateChapters(chapters: List<IndexedSegment>) {
        _chapters.update { _ -> chapters }
    }

    fun selectChapter(index: Int) {
        val time = chapters.value[index].start
        seekTo(time.toInt())
    }

    fun updateChapter(index: Long) {
        if (chapters.value.isEmpty() || index == -1L) return
        _currentChapter.update { chapters.value.getOrNull(index.toInt()) ?: return }
    }

    fun addAudio(uri: Uri) {
        val url = uri.toString()
        val isContentUri = url.startsWith("content://")
        val path = (if (isContentUri) uri.openContentFd(context) else url)
            ?: return
        val name = if (isContentUri) uri.getFileName(context) else null
        if (name == null) {
            mpv.command("audio-add", path, "cached")
        } else {
            mpv.command("audio-add", path, "cached", name)
        }
    }

    /** Called when the user picks an audio track; remembers its language for this anime. */
    fun selectAudio(id: Int) {
        mpv.setPropertyInt("aid", id)
        followAudioWithSubtitles(id)
        val track = audioTracks.value.firstOrNull { it.id == id }?.takeIf { it.id != -1 } ?: return
        rememberTracks { it.copy(audio = RememberedTrack.of(track)) }
        val target = audioTarget ?: return
        val setting = LanguageTags.normalize(track.language)?.let(target::settingForLanguage)
            ?: target.settingForLabel(track.name)
            ?: return
        saveAudioLanguage(setting)
    }

    /** Switches to the subtitles made for audio track [audioId], see [SubtitlesForAudio]. */
    private fun followAudioWithSubtitles(audioId: Int) {
        val audio = audioTracks.value.firstOrNull { it.id == audioId && it.id != -1 } ?: return
        val currentSid = mpv.getPropertyInt("sid") ?: return
        val subtitle = SubtitlesForAudio.subtitleFor(subtitleTracks.value, currentSid, audio) ?: return
        logcat { "Subtitles follow audio '${audio.name}': '${subtitle.name}'" }
        mpv.setPropertyInt("sid", subtitle.id)
    }

    private fun saveAudioLanguage(setting: String) {
        val anime = currentAnime.value?.takeIf { it.id >= 0 } ?: return
        viewModelScope.launchIO {
            val current = getAnime.await(anime.id) ?: return@launchIO
            if (current.audioLanguage == setting) return@launchIO
            setAnimeAudioLanguage.await(anime.id, setting)
            audioTarget = getAnimeAudioLanguage.await(current.copy(audioLanguage = setting))
        }
    }

    fun updateAudio(id: Int) {
        _selectedAudio.update { id }
    }

    fun addSubtitle(uri: Uri) {
        val url = uri.toString()
        val isContentUri = url.startsWith("content://")
        val path = (if (isContentUri) uri.openContentFd(context) else url)
            ?: return
        val name = if (isContentUri) uri.getFileName(context) else null
        if (name == null) {
            mpv.command("sub-add", path, "cached")
        } else {
            mpv.command("sub-add", path, "cached", name)
        }
    }

    fun selectSub(id: Int) {
        val selectedSubs = selectedSubtitles.value
        _selectedSubtitles.update {
            when (id) {
                selectedSubs.first -> Pair(selectedSubs.second, -1)

                selectedSubs.second -> Pair(selectedSubs.first, -1)

                else -> {
                    if (selectedSubs.first != -1) {
                        Pair(selectedSubs.first, id)
                    } else {
                        Pair(id, -1)
                    }
                }
            }
        }
        val (primary, secondary) = _selectedSubtitles.value
        if (secondary == -1) {
            mpv.setPropertyBoolean("secondary-sid", false)
        } else {
            mpv.setPropertyInt("secondary-sid", secondary)
        }
        if (primary == -1) {
            mpv.setPropertyBoolean("sid", false)
        } else {
            mpv.setPropertyInt("sid", primary)
        }
        val subtitle = subtitleTracks.value.firstOrNull { it.id == primary }
        val isOnlineSubtitle = subtitle != null && subtitle == onlineSubtitleTrack()
        rememberOnlineSubtitleSelected(isOnlineSubtitle)
        // It is only for this episode, so the choice for the others stays
        if (isOnlineSubtitle) return rememberSubtitlesOn()
        rememberTracks { it.copy(subtitle = subtitle?.let(RememberedTrack::of) ?: RememberedTrack.OFF) }
    }

    private val _onlineSubtitlesState = MutableStateFlow(OnlineSubtitlesState())
    val onlineSubtitlesState = _onlineSubtitlesState.asStateFlow()
    private var onlineSubtitlesJob: Job? = null
    private var onlineSubtitlesEpisode: String? = null

    /** The online subtitle added to the playing video, if any. */
    @Volatile
    private var onlineSubtitle: StoredSubtitle? = null
    private val onlineSubtitleTitle by lazy { context.stringResource(TLMR.strings.online_subtitles) }

    /** Opens the online subtitle search, and searches the current episode unless that was done. */
    fun openOnlineSubtitles() {
        showSheet(Sheets.OnlineSubtitles)
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val state = onlineSubtitlesState.value
        val isSameEpisode = onlineSubtitlesEpisode == episode.url
        val hasProviders = onlineSubtitles.hasProviders
        // Failed searches are tried again: the key may have been corrected
        val isDone = state.isSearching || state.search?.failures?.isEmpty() == true || state.downloading != null
        if (isSameEpisode && state.hasProviders && isDone) return

        onlineSubtitlesEpisode = episode.url
        val query = state.query.takeIf { isSameEpisode }
        onlineSubtitlesJob?.cancel()
        _onlineSubtitlesState.update { OnlineSubtitlesState(hasProviders = hasProviders, query = query) }
        if (!hasProviders) return
        onlineSubtitlesJob = viewModelScope.launchIO {
            search(query ?: onlineSubtitles.queryFor(anime, episode))
        }
    }

    fun searchOnlineSubtitles(query: SubtitleQuery) {
        onlineSubtitlesJob?.cancel()
        onlineSubtitlesJob = viewModelScope.launchIO { search(query) }
    }

    private suspend fun search(query: SubtitleQuery) {
        _onlineSubtitlesState.update { OnlineSubtitlesState(query = query, isSearching = true) }
        val search = onlineSubtitles.search(query)
        currentCoroutineContext().ensureActive()
        _onlineSubtitlesState.update { it.copy(isSearching = false, search = search) }
    }

    /** Downloads [result], keeps it for the current episode and switches to it. */
    fun pickOnlineSubtitle(result: SubtitleResult) {
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        _onlineSubtitlesState.update { it.copy(downloading = result, downloadFailure = null) }
        onlineSubtitlesJob?.cancel()
        onlineSubtitlesJob = viewModelScope.launchIO {
            try {
                val subtitle = onlineSubtitles.pick(result, anime, episode, currentSource.value)
                _onlineSubtitlesState.update { it.copy(downloading = null) }
                withUIContext {
                    if (currentEpisode.value?.id != episode.id) return@withUIContext
                    subtitleTracks.value.filter { it.name == onlineSubtitleTitle }
                        .forEach { mpv.command("sub-remove", it.id.toString()) }
                    if (addOnlineSubtitle(subtitle, "select")) rememberSubtitlesOn()
                    if (sheetShown.value == Sheets.OnlineSubtitles) dismissSheet()
                }
            } catch (e: SubtitleException) {
                val failure = SubtitleSearch.Failure(result.provider, e.reason)
                _onlineSubtitlesState.update { it.copy(downloading = null, downloadFailure = failure) }
            }
        }
    }

    /** The subtitle kept for the current episode, for [addStoredOnlineSubtitle] to add to the video just opened. */
    suspend fun findStoredOnlineSubtitle(): StoredSubtitle? {
        onlineSubtitle = null
        val anime = currentAnime.value ?: return null
        val episode = currentEpisode.value?.toDomainEpisode() ?: return null
        return episodeSubtitles.find(anime, episode, currentSource.value)
    }

    /** Adds [subtitle] to the video just opened, without selecting it. */
    fun addStoredOnlineSubtitle(subtitle: StoredSubtitle) {
        addOnlineSubtitle(subtitle, "auto")
    }

    private fun addOnlineSubtitle(subtitle: StoredSubtitle, flag: String): Boolean {
        val path = subtitle.uri.resolveUri(context) ?: return false
        mpv.command("sub-add", path, flag, onlineSubtitleTitle, subtitle.language)
        onlineSubtitle = subtitle
        return true
    }

    private fun onlineSubtitleTrack(): VideoTrack? {
        if (onlineSubtitle == null) return null
        return subtitleTracks.value.lastOrNull { it.name == onlineSubtitleTitle }
    }

    private fun rememberOnlineSubtitleSelected(isSelected: Boolean) {
        if (onlineSubtitle == null) return
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        trackChoiceWrites.trySend { episodeSubtitles.setSelected(anime, episode, isSelected) }
    }

    private fun rememberSubtitlesOn() {
        rememberTracks { tracks -> tracks.copy(subtitle = tracks.subtitle?.takeUnless { it.off }) }
    }

    /** The tracks last picked in the current source, unless remembering them is turned off. */
    private fun rememberedTracks(): RememberedTracks {
        val sourceId = currentSource.value?.id
        if (sourceId == null || !playerPreferences.rememberTrackChoices().get()) return RememberedTracks()
        return RememberedTracksStore.shared(context).get(sourceId)
    }

    private fun rememberTracks(change: (RememberedTracks) -> RememberedTracks) {
        val sourceId = currentSource.value?.id ?: return
        if (!playerPreferences.rememberTrackChoices().get()) return
        // One writer in pick order, and not cancelled when the player closes right after a pick
        trackChoiceWrites.trySend { RememberedTracksStore.shared(context).update(sourceId, change) }
    }

    fun updateSubtitle(sid: Int, secondarySid: Int) {
        _selectedSubtitles.update { Pair(sid, secondarySid) }
    }

    /** Returns false when [pos] is a jump mpv made by itself, which isn't watched time. */
    fun updatePlayBackPos(pos: Float): Boolean {
        stallDetector.onPosition(pos)
        val videoDuration = duration.value
        if (!earlyEndDetector.onPosition(pos, videoDuration)) return false
        // The paused phone still reports its own, older position (a resize redraws by seeking); while
        // casting, the device's position is the one shown and saved.
        if (isCasting.value) return false
        if (!paused.value) forgetCastPosition()
        // Moving past the end isn't watching it: the episode would be marked as seen
        if (!isPreviewingVideo) onSecondReached(pos.toInt(), videoDuration.toInt())
        _pos.update { pos }
        return true
    }

    private var lastThumbnailFetch = 0L

    fun updateSeekPos(pos: Float) {
        _seekPosition.update { _ -> pos }

        val thumbInfo = thumbnailInfo.value ?: return
        val info = thumbInfo.tileInfo.lastOrNull { it.timeMs <= pos * 1000L }
        if (info != null) {
            val tileBitmap = thumbnailTileCache[info.imageIndex]
            if (tileBitmap != null) {
                createThumbnail(tileBitmap, info)
            } else {
                val now = System.currentTimeMillis()
                if (now - lastThumbnailFetch < 2.seconds.inWholeMilliseconds) return
                lastThumbnailFetch = now

                thumbnailFetchJob?.cancel()
                thumbnailFetchJob = viewModelScope.launchIO {
                    val source = currentSource.value as? AnimeHttpSource ?: return@launchIO

                    try {
                        val tileUrl = thumbInfo.imageTileUrls[info.imageIndex]
                        val bitmap = source.getImageTile(tileUrl)
                        if (bitmap != null) {
                            withUIContext {
                                thumbnailTileCache[info.imageIndex] = bitmap
                                createThumbnail(bitmap, info)
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        logcat(LogPriority.ERROR, e) { "Failed to fetch thumbnails tiles" }
                    }
                }
            }
        }
    }

    private fun createThumbnail(tileBitmap: Bitmap, tileInfo: TileInfo) {
        val thumbnail = Bitmap.createBitmap(tileBitmap, tileInfo.x, tileInfo.y, tileInfo.width, tileInfo.height)
        _thumbnailImage.update { _ -> thumbnail.asImageBitmap() }
    }

    fun updateIsSeeking(value: Boolean) {
        _isSeeking.update { _ -> value }
        if (!value) {
            _thumbnailImage.update { _ -> null }
        }
    }

    fun updateReadAhead(value: Long) {
        _readAhead.update { value.toFloat() }
    }

    private fun updatePausedState() {
        if (pausedState.value == null) {
            _pausedState.update { _ -> paused.value }
        }
    }

    private fun setPausedState() {
        pausedState.value?.let {
            // A video that finishes loading while casting would otherwise start playing on the phone too.
            if (it || isCasting.value) {
                pause()
            } else {
                unpause()
            }

            _pausedState.update { _ -> null }
        }
    }

    /** The user's play/pause toggle. Lifecycle pauses call [pause] directly and stay local. */
    fun pauseUnpause() {
        activeCastRemote?.let {
            if (paused.value) it.play() else it.pause()
            _paused.update { paused -> !paused }
            return
        }
        if (paused.value) {
            unpause()
        } else {
            pause()
        }
    }

    /** Pauses the phone; while casting the button keeps showing what the receiver does. */
    fun pause() {
        mpv.setPropertyBoolean("pause", true)
        if (!isCasting.value) _paused.update { true }
    }

    /** Plays on the phone, which stays paused while casting, whatever asks for it: a closed dialog, a gesture. */
    fun unpause() {
        if (isCasting.value) return
        mpv.setPropertyBoolean("pause", false)
        _paused.update { false }
    }

    /** Follows what mpv says of itself. Setting it again from here would undo a newer change, and so on forever. */
    fun onPlayerPausedChanged(isPaused: Boolean) {
        if (!isCasting.value) _paused.update { isPaused }
    }

    fun showControls() {
        if (sheetShown.value != Sheets.None ||
            panelShown.value != Panels.None ||
            dialogShown.value != Dialogs.None
        ) {
            return
        }
        _controlsShown.update { true }
    }

    fun hideControls() {
        _controlsShown.update { false }
    }

    fun hideSeekBar() {
        _seekBarShown.update { false }
    }

    fun showSeekBar() {
        if (sheetShown.value != Sheets.None) return
        _seekBarShown.update { true }
    }

    fun lockControls() {
        _areControlsLocked.update { true }
    }

    fun unlockControls() {
        _areControlsLocked.update { false }
    }

    fun dismissSheet() {
        _dismissSheet.update { _ -> true }
    }

    private fun resetDismissSheet() {
        _dismissSheet.update { _ -> false }
    }

    fun showSheet(sheet: Sheets) {
        sheetShown.update { sheet }
        // The user is about to pick a video, so every hoster is worth extracting now.
        if (sheet == Sheets.QualityTracks) loadAllPendingHosters()
        if (sheet == Sheets.None) {
            resetDismissSheet()
            showControls()
        } else {
            hideControls()
            panelShown.update { Panels.None }
            dialogShown.update { Dialogs.None }
        }
    }

    fun showPanel(panel: Panels) {
        panelShown.update { panel }
        if (panel == Panels.None) {
            showControls()
        } else {
            hideControls()
            sheetShown.update { Sheets.None }
            dialogShown.update { Dialogs.None }
        }
    }

    fun showDialog(dialog: Dialogs) {
        dialogShown.update { dialog }
        if (dialog == Dialogs.None) {
            showControls()
        } else {
            hideControls()
            sheetShown.update { Sheets.None }
            panelShown.update { Panels.None }
        }
    }

    // A seek on the phone, even while paused, moves it away from where the cast device stopped.
    private fun forgetCastPosition() {
        currentEpisode.value?.id?.let(CastProgressSync::forgetLastSeen)
    }

    fun seekBy(offset: Int, precise: Boolean = false) {
        activeCastRemote?.let { return it.seekBy(offset) }
        forgetCastPosition()
        earlyEndDetector.onSeekRequested()
        mpv.command("seek", offset.toString(), if (precise) "relative+exact" else "relative")
    }

    fun seekTo(position: Int, precise: Boolean = true) {
        activeCastRemote?.let { return it.seekTo(position.coerceAtLeast(0).toDouble()) }
        seekLocally(position, precise)
    }

    private fun seekLocally(position: Int, precise: Boolean = true) {
        if (position !in 0..(mpv.getPropertyInt("duration") ?: 0)) return
        forgetCastPosition()
        earlyEndDetector.onSeekRequested()
        mpv.command("seek", position.toString(), if (precise) "absolute" else "absolute+keyframes")
    }

    /**
     * Shows the frame near [position] while the user is still swiping; reaching the end would start the next episode.
     * While casting only the final seek goes to the receiver, which can't follow one every few frames.
     */
    fun previewSeek(position: Int) {
        if (isCasting.value) return
        val lastPosition = (duration.value.toInt() - PREVIEW_SEEK_END_MARGIN_SECONDS).coerceAtLeast(0)
        seekTo(position.coerceIn(0, lastPosition), precise = false)
    }

    /** Seeks to an exact position, for what has to match another device. */
    fun seekToMillis(positionMillis: Long) {
        forgetCastPosition()
        earlyEndDetector.onSeekRequested()
        mpv.command("seek", (positionMillis / 1000.0).toString(), "absolute+exact")
    }

    /** Pauses the video and moves it along with the seek bar, until [endSeekBarPreview]. */
    fun previewSeekBar(position: Float) {
        if (isCasting.value) return
        if (!isPreviewingSeekBar) {
            isPreviewingSeekBar = true
            resumeAfterSeekBarPreview = !paused.value
            pause()
        }
        val now = SystemClock.uptimeMillis()
        if (now - lastSeekBarPreviewAt < LIVE_SEEK_INTERVAL_MS) return
        lastSeekBarPreviewAt = now
        previewSeek(position.toInt())
    }

    fun endSeekBarPreview() {
        if (!isPreviewingSeekBar) return
        isPreviewingSeekBar = false
        if (resumeAfterSeekBarPreview) unpause()
    }

    fun changeBrightnessTo(
        brightness: Float,
    ) {
        currentBrightness.update { _ -> brightness.coerceIn(-0.75f, 1f) }
    }

    fun displayBrightnessSlider() {
        isBrightnessSliderShown.update { true }
    }

    val maxVolume: Int get() = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    fun changeVolumeBy(change: Int) {
        activeCastRemote?.let { return it.stepVolume(change.toFloat() / maxVolume) }
        val mpvVolume = mpv.getPropertyInt("volume") ?: 100
        if (volumeBoostCap > 0 && currentVolume.value == maxVolume) {
            if (mpvVolume == 100 && change < 0) changeVolumeTo(currentVolume.value + change)
            val finalMPVVolume = (mpvVolume + change).coerceAtLeast(100)
            if (finalMPVVolume in 100..volumeBoostCap + 100) {
                changeMPVVolumeTo(finalMPVVolume)
                return
            }
        }
        changeVolumeTo(currentVolume.value + change)
    }

    fun changeVolumeTo(volume: Int) {
        val newVolume = volume.coerceIn(0..maxVolume)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            newVolume,
            0,
        )
        currentVolume.update { newVolume }
    }

    fun changeMPVVolumeTo(volume: Int) {
        mpv.setPropertyInt("volume", volume)
    }

    fun setMPVVolume(volume: Int) {
        if (volume != currentMPVVolume.value) displayVolumeSlider()
        currentMPVVolume.update { volume }
    }

    fun displayVolumeSlider() {
        isVolumeSliderShown.update { true }
    }

    /** Plays at [HOLD_SPEED], or at the current speed if it's already faster, until [endSpeedHold]. */
    fun startSpeedHold() {
        if (isHoldingSpeed) return
        val currentSpeed = playbackSpeed.value
        speedBeforeHold = currentSpeed
        val holdSpeed = maxOf(HOLD_SPEED, currentSpeed)
        mpv.setPropertyDouble("speed", holdSpeed.toDouble())
        playerUpdate.update { PlayerUpdates.HoldSpeed(holdSpeed) }
    }

    /** Plays at [speed]. During a hold, it also replaces the speed that comes back when it ends. */
    fun swipeSpeedTo(speed: Float) {
        mpv.setPropertyDouble("speed", speed.toDouble())
        if (isHoldingSpeed) {
            speedBeforeHold = speed
            playerUpdate.update { PlayerUpdates.HoldSpeed(speed) }
        }
    }

    fun endSpeedHold() {
        val previousSpeed = speedBeforeHold ?: return
        speedBeforeHold = null
        mpv.setPropertyDouble("speed", previousSpeed.toDouble())
        // Leaving the player stops listening to mpv, and the next hold would restore the old speed.
        playbackSpeed.update { previousSpeed }
        playerUpdate.update { PlayerUpdates.None }
    }

    fun displaySpeedSlider() {
        isSpeedSliderShown.update { true }
    }

    fun setAutoPlay(value: Boolean) {
        val textRes = if (value) {
            AYMR.strings.enable_auto_play
        } else {
            AYMR.strings.disable_auto_play
        }
        playerUpdate.update { PlayerUpdates.ShowTextResource(textRes) }
        playerPreferences.autoplayEnabled().set(value)
    }

    fun resetVideoZoom() {
        videoZoom.reset()
        playerUpdate.update { PlayerUpdates.ShowText("100%") }
    }

    @Suppress("DEPRECATION")
    fun changeVideoAspect(aspect: VideoAspect) {
        videoZoom.reset()
        mpv.applyVideoAspect(aspect, videoSurfaceAspect())
        playerPreferences.aspectState().set(aspect)
        playerUpdate.update { PlayerUpdates.AspectRatio }
    }

    /** Aspect ratio of the surface mpv renders into, which is smaller than the screen in tabletop mode. */
    private fun videoSurfaceAspect(): Double {
        val width = mpv.getPropertyInt("osd-width") ?: 0
        val height = mpv.getPropertyInt("osd-height") ?: 0
        if (width > 0 && height > 0) return width / height.toDouble()
        val dm = context.resources.displayMetrics
        return dm.widthPixels / dm.heightPixels.toDouble()
    }

    // The rotate button only lasts for this player session, so the setting keeps the user's choice.
    private val _orientationOverride = MutableStateFlow<PlayerOrientation?>(null)
    val orientationOverride = _orientationOverride.asStateFlow()

    fun cycleScreenRotations() {
        val current = _orientationOverride.value ?: playerPreferences.defaultPlayerOrientationType().get()
        val next = when (current) {
            PlayerOrientation.Landscape,
            PlayerOrientation.ReverseLandscape,
            PlayerOrientation.SensorLandscape,
            -> PlayerOrientation.SensorPortrait

            else -> PlayerOrientation.SensorLandscape
        }
        _orientationOverride.value = next
    }

    fun handleLuaInvocation(property: String, value: String) {
        val data = value
            .removePrefix("\"")
            .removeSuffix("\"")
            .ifEmpty { return }

        when (property.substringAfterLast("/")) {
            "show_text" -> playerUpdate.update { PlayerUpdates.ShowText(data) }

            "button_error" -> {
                val message = context.stringResource(TLMR.strings.player_custom_button_runtime_error, data)
                if (sheetShown.value == Sheets.More) {
                    playerUpdate.value = PlayerUpdates.ShowText(message)
                } else {
                    eventChannel.trySend(Event.ShowToast(message))
                }
            }

            "toggle_ui" -> {
                when (data) {
                    "show" -> showControls()

                    "toggle" -> {
                        if (controlsShown.value) hideControls() else showControls()
                    }

                    "hide" -> {
                        sheetShown.update { Sheets.None }
                        panelShown.update { Panels.None }
                        dialogShown.update { Dialogs.None }
                        hideControls()
                    }
                }
            }

            "show_panel" -> {
                when (data) {
                    "subtitle_settings" -> showPanel(Panels.SubtitleSettings)
                    "subtitle_delay" -> showPanel(Panels.SubtitleDelay)
                    "audio_delay" -> showPanel(Panels.AudioDelay)
                    "video_filters" -> showPanel(Panels.VideoFilters)
                }
            }

            "set_button_title" -> {
                _primaryButtonTitle.update { _ -> data }
            }

            "reset_button_title" -> {
                _customButtons.value.getButtons().firstOrNull { it.isFavorite }?.let {
                    setPrimaryCustomButtonTitle(it)
                }
            }

            "switch_episode" -> {
                when (data) {
                    "n" -> changeEpisode(false)
                    "p" -> changeEpisode(true)
                }
            }

            "launch_int_picker" -> {
                val (title, nameFormat, start, stop, step, pickerProperty) = data.split("|")
                val defaultValue = mpv.getPropertyInt(pickerProperty) ?: 0
                showDialog(
                    Dialogs.IntegerPicker(
                        defaultValue = defaultValue,
                        minValue = start.toInt(),
                        maxValue = stop.toInt(),
                        step = step.toInt(),
                        nameFormat = nameFormat,
                        title = title,
                        onChange = { mpv.setPropertyInt(pickerProperty, it) },
                        onDismissRequest = { showDialog(Dialogs.None) },
                    ),
                )
            }

            "pause" -> {
                when (data) {
                    "pause" -> pause()
                    "unpause" -> unpause()
                    "pauseunpause" -> pauseUnpause()
                }
            }

            "seek_to_with_text" -> {
                val (seekValue, text) = data.split("|", limit = 2)
                seekToWithText(seekValue.toInt(), text)
            }

            "seek_by_with_text" -> {
                val (seekValue, text) = data.split("|", limit = 2)
                seekByWithText(seekValue.toInt(), text)
            }

            "seek_by" -> seekByWithText(data.toInt(), null)

            "seek_to" -> seekToWithText(data.toInt(), null)

            "toggle_button" -> {
                fun showButton() {
                    if (_primaryButton.value == null) {
                        _primaryButton.update {
                            customButtons.value.getButtons().firstOrNull { it.isFavorite }
                        }
                    }
                }

                when (data) {
                    "show" -> showButton()
                    "hide" -> _primaryButton.update { null }
                    "toggle" -> if (_primaryButton.value == null) showButton() else _primaryButton.update { null }
                }
            }

            "software_keyboard" -> when (data) {
                "show" -> eventChannel.trySend(Event.SetKeyboardVisibility(true))
                "hide" -> eventChannel.trySend(Event.SetKeyboardVisibility(false))
                "toggle" -> eventChannel.trySend(Event.SetKeyboardVisibility(null))
            }
        }

        mpv.setPropertyString(property, "")
    }

    private operator fun <T> List<T>.component6(): T = get(5)

    private val doubleTapToSeekDuration = gesturePreferences.skipLengthPreference().get()
    private val preciseSeek = gesturePreferences.playerSmoothSeek().get()
    private val showSeekBar = gesturePreferences.showSeekBar().get()

    private fun seekToWithText(seekValue: Int, text: String?) {
        _isSeekingForwards.value = seekValue > 0
        _doubleTapSeekAmount.value = seekValue - pos.value.toInt()
        _seekText.update { _ -> text }
        seekTo(seekValue, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    private fun seekByWithText(value: Int, text: String?) {
        _doubleTapSeekAmount.update {
            if ((value < 0 && it < 0) ||
                pos.value + value > duration.value
            ) {
                0
            } else {
                it + value
            }
        }
        _seekText.update { text }
        _isSeekingForwards.value = value > 0
        seekBy(value, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    fun updateSeekAmount(amount: Int) {
        _doubleTapSeekAmount.update { _ -> amount }
    }

    fun updateSeekText(value: String?) {
        _seekText.update { _ -> value }
    }

    fun leftSeek() {
        if (pos.value > 0) {
            _doubleTapSeekAmount.value -= doubleTapToSeekDuration
        }
        _isSeekingForwards.value = false
        seekBy(-doubleTapToSeekDuration, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    fun rightSeek() {
        if (pos.value < duration.value) {
            _doubleTapSeekAmount.value += doubleTapToSeekDuration
        }
        _isSeekingForwards.value = true
        seekBy(doubleTapToSeekDuration, preciseSeek)
        if (showSeekBar) showSeekBar()
    }

    /**
     * Reset state when changing episodes
     */
    fun resetState() {
        _pausedState.update { _ -> false }
        pendingHosters.clear()
        failedVideoReload?.cancel()
        _hosterState.update { _ -> emptyList() }
        _hosterList.update { _ -> emptyList() }
        _hosterExpandedList.update { _ -> emptyList() }
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        stopStallWatchdog()
        fallbackSearch.cancel()
        thumbnailTileCache.clear()
        thumbnailFetchJob?.cancel()
        lastThumbnailFetch = 0L
        _currentVideo.update { _ -> null }
    }

    fun changeEpisode(previous: Boolean, autoPlay: Boolean = false) {
        if (previous && !hasPreviousEpisode.value) {
            eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_prev_episode)))
            return
        }

        if (!previous && !hasNextEpisode.value) {
            eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_next_episode)))
            return
        }

        val queueIndex = playbackQueue.indexOfFirst { it.second == currentEpisode.value?.id }
        val target = if (queueIndex >= 0) playbackQueue.getOrNull(queueIndex + if (previous) -1 else 1) else null
        eventChannel.trySend(
            if (target != null && target.first != currentAnime.value?.id) {
                Event.ChangeQueueTitle(target.first, target.second)
            } else {
                Event.ChangeEpisode(target?.second ?: getAdjacentEpisodeId(previous), autoPlay)
            },
        )
    }

    fun handleLeftDoubleTap() {
        when (gesturePreferences.leftDoubleTapGesture().get()) {
            SingleActionGesture.Seek -> {
                leftSeek()
            }

            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapLeft.keyCode)
            }

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> changeEpisode(true)
        }
    }

    fun handleCenterDoubleTap() {
        when (gesturePreferences.centerDoubleTapGesture().get()) {
            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapCenter.keyCode)
            }

            SingleActionGesture.Seek -> {}

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> {}
        }
    }

    fun handleRightDoubleTap() {
        when (gesturePreferences.rightDoubleTapGesture().get()) {
            SingleActionGesture.Seek -> {
                rightSeek()
            }

            SingleActionGesture.PlayPause -> {
                pauseUnpause()
            }

            SingleActionGesture.Custom -> {
                mpv.command("keypress", CustomKeyCodes.DoubleTapRight.keyCode)
            }

            SingleActionGesture.None -> {}

            SingleActionGesture.Switch -> changeEpisode(false)
        }
    }

    override fun onCleared() {
        VideoCacheProxy.stopPrefetching()
        trackChoiceWrites.close()
        if (currentEpisode.value != null) {
            saveWatchingProgress(currentEpisode.value!!)
            clearVideoCacheIfSeen(currentEpisode.value!!)
            episodeToDownload?.let {
                downloadManager.addDownloadsToStartOfQueue(listOf(it))
            }
        }
    }

    // Waits until the player leaves the episode, its cache is still being read while it plays.
    private fun clearVideoCacheIfSeen(episode: Episode) {
        // Its own source and the fallback source it may have played from
        val sourceIds = setOfNotNull(currentAnime.value?.source, currentSource.value?.id)
        if (!episode.seen) return
        // Not viewModelScope, it's already cancelled when called from onCleared.
        ProcessLifecycleOwner.get().lifecycleScope.launchIO {
            sourceIds.forEach { VideoCacheProxy.clearFinishedEpisodes(context, it, listOf(episode.url)) }
        }
    }

    /**
     * Shows the cast device's position and, while it plays this same episode, saves its progress
     * like local playback does. A queue may have moved the device on to another episode.
     */
    fun updateCastProgress(position: Float, castDuration: Float, castEpisodeId: Long?) {
        _pos.update { position }
        if (castEpisodeId == null || castEpisodeId != currentEpisode.value?.id) return
        // The phone may not have loaded the video yet, so its duration can be 0 and would skip the
        // save; the device's own duration is used first. Nothing is saved only when neither is known.
        onSecondReached(position.toInt(), castDuration.toInt().takeIf { it > 0 } ?: duration.value.toInt())
    }

    /**
     * The receiver played the episode to its end, which [CastProgressSync] saves. It counts as
     * completed here too, so playing on past the threshold doesn't update trackers again. With
     * [advance], goes on to the next episode, which [CastManager] then sends to the receiver.
     */
    fun onCastFinished(advance: Boolean) {
        currentEpisode.value?.takeUnless { incognitoMode }?.let {
            it.seen = true
            episodeCompletion.complete(it.id)
        }
        if (advance && hasNextEpisode.value) changeEpisode(previous = false, autoPlay = true)
    }

    fun resumeFromCast() {
        val lastPosition = _pos.value

        logcat { "Reanudando el video local desde: $lastPosition segundos" }

        if (lastPosition > 0) {
            // The local player, not the receiver: the cast is ending while this runs.
            seekLocally(lastPosition.toInt())
        }
    }

    // ====== OLD ======

    val incognitoMode: Boolean by lazy { runBlocking { getIncognitoState.await(currentAnime.value?.source) } }
    private val downloadAheadAmount = downloadPreferences.autoDownloadWhileWatching.get()

    internal val relativeTime = uiPreferences.relativeTime.get()
    internal val dateFormat = UiPreferences.dateFormat(uiPreferences.dateFormat.get())

    /**
     * The position in the current video. Used to restore from process kill.
     */
    private var episodePosition = savedState.get<Long>("episode_position")
        set(value) {
            savedState["episode_position"] = value
            field = value
        }

    /**
     * The current video's quality index. Used to restore from process kill.
     */
    private var qualityIndex = savedState.get<Pair<Int, Int>>("quality_index") ?: Pair(-1, -1)
        set(value) {
            savedState["quality_index"] = value
            field = value
        }

    /**
     * The episode id of the currently loaded episode. Used to restore from process kill.
     */
    private var episodeId = savedState.get<Long>("episode_id") ?: -1L
        set(value) {
            savedState["episode_id"] = value
            field = value
        }

    private var episodeToDownload: AnimeDownload? = null

    private var playbackQueue = emptyList<Pair<Long, Long>>()
    private var queueDownloadsOnly = false

    fun getCurrentEpisodeIndex(): Int {
        return currentPlaylist.value.indexOfFirst { currentEpisode.value?.id == it.id }
    }

    private fun getAdjacentEpisodeId(previous: Boolean): Long {
        val newIndex = if (previous) getCurrentEpisodeIndex() - 1 else getCurrentEpisodeIndex() + 1

        return when {
            previous && getCurrentEpisodeIndex() == 0 -> -1L
            !previous && currentPlaylist.value.lastIndex == getCurrentEpisodeIndex() -> -1L
            else -> currentPlaylist.value.getOrNull(newIndex)?.id ?: -1L
        }
    }

    /** The episode that follows this one, in the queue of downloads if one is being played. */
    fun nextEpisodeId(): Long? {
        val queueIndex = playbackQueue.indexOfFirst { it.second == currentEpisode.value?.id }
        if (queueIndex >= 0) return playbackQueue.getOrNull(queueIndex + 1)?.second
        return getAdjacentEpisodeId(previous = false).takeIf { it != -1L }
    }

    fun updateEpisodeNavigation() {
        val queueIndex = playbackQueue.indexOfFirst { it.second == currentEpisode.value?.id }
        val (index, lastIndex) = if (queueIndex >= 0) {
            queueIndex to playbackQueue.lastIndex
        } else {
            getCurrentEpisodeIndex() to currentPlaylist.value.lastIndex
        }
        updateHasPreviousEpisode(index > 0)
        updateHasNextEpisode(index < lastIndex)
    }

    fun updateHasNextEpisode(value: Boolean) {
        _hasNextEpisode.update { _ -> value }
    }

    fun updateHasPreviousEpisode(value: Boolean) {
        _hasPreviousEpisode.update { _ -> value }
    }

    fun showEpisodeListDialog() {
        if (currentAnime.value != null) {
            showDialog(Dialogs.EpisodeList)
        }
    }

    /**
     * Called when the activity is saved and not changing configurations. It updates the database
     * to persist the current progress of the active episode.
     */
    fun onSaveInstanceStateNonConfigurationChange() {
        if (isNetworkStreamSession) return
        val currentEpisode = currentEpisode.value ?: return
        viewModelScope.launchNonCancellable {
            saveEpisodeProgress(currentEpisode)
        }
    }

    // ====== Initialize anime, episode, hoster, and video list ======

    fun updateIsLoadingHosters(value: Boolean) {
        _isLoadingHosters.update { _ -> value }
    }

    /**
     * Whether this viewModel is initialized with the correct episode.
     */
    private fun needsInit(animeId: Long, episodeId: Long): Boolean {
        return currentAnime.value?.id != animeId || currentEpisode.value?.id != episodeId
    }

    data class InitResult(
        val hosterList: List<Hoster>?,
        val videoIndex: Pair<Int, Int>,
        val position: Long?,
    )

    private var currentHosterList: List<Hoster>? = null
    private var isNetworkStreamSession: Boolean = false

    class ExceptionWithStringResource(
        message: String,
        val stringResource: StringResource,
    ) : Exception(message)

    suspend fun init(
        animeId: Long,
        initialEpisodeId: Long,
        hostList: String,
        hostIndex: Int,
        vidIndex: Int,
        queue: List<Pair<Long, Long>> = emptyList(),
        queueDownloadsOnly: Boolean = false,
    ): Pair<InitResult, Result<Boolean>> {
        val defaultResult = InitResult(currentHosterList, qualityIndex, null)
        isNetworkStreamSession = false
        if (!needsInit(animeId, initialEpisodeId) && playbackQueue == queue) {
            return Pair(defaultResult, Result.success(true))
        }
        // A search for the previous episode, maybe waiting on the user, isn't for this one
        fallbackSearch.cancel()
        playbackQueue = queue
        this.queueDownloadsOnly = queueDownloadsOnly
        if (playbackQueue.isNotEmpty()) qualityIndex = Pair(-1, -1)
        return try {
            val anime = getAnime.await(animeId)
            if (anime != null) {
                _currentAnime.update { _ -> anime }
                animeTitle.update { _ -> anime.title }
                sourceManager.isInitialized.first { it }
                episodeId = initialEpisodeId

                val buttons = getCustomButtons.getAll()
                setCustomButtons(buttons)

                checkTrackers(anime)

                updateEpisodeList(anime)

                val episode = currentPlaylist.value.first { it.id == episodeId }
                val source = sourceManager.getOrStub(anime.source)

                _currentEpisode.update { _ -> episode }
                _currentSource.update { _ -> source }
                crossSourceTried.clear()
                audioTarget = resolveAudioTarget(anime)

                updateEpisode(episode)

                updateEpisodeNavigation()

                // Write to mpv table
                val parentTitle = anime.parentId?.let { getAnime.await(it)?.title } ?: ""
                mpv.setPropertyString("user-data/current-anime/anime-title", anime.title)
                mpv.setPropertyString("user-data/current-anime/parent-title", parentTitle)
                mpv.setPropertyInt("user-data/current-anime/intro-length", getAnimeSkipIntroLength())
                mpv.setPropertyString(
                    "user-data/current-anime/category",
                    getAnimeCategories.await(anime.id).joinToString {
                        it.name
                    },
                )

                val currentEp = currentEpisode.value
                    ?: throw ExceptionWithStringResource("No episode loaded", AYMR.strings.no_episode_loaded)
                if (hostList.isNotBlank()) {
                    currentHosterList = hostList.toHosterList().ifEmpty {
                        currentHosterList = null
                        throw ExceptionWithStringResource(
                            "Hoster selected from empty list",
                            AYMR.strings.select_hoster_from_empty_list,
                        )
                    }
                    qualityIndex = Pair(hostIndex, vidIndex)
                } else {
                    episodeHosters(currentEp, anime, source)
                        .takeIf { it.isNotEmpty() }
                        ?.also { currentHosterList = it }
                        ?: run {
                            currentHosterList = null
                            throw ExceptionWithStringResource("Hoster list is empty", AYMR.strings.no_hosters)
                        }
                }

                val result = InitResult(
                    hosterList = currentHosterList,
                    videoIndex = qualityIndex,
                    position = episodePosition,
                )
                Pair(result, Result.success(true))
            } else {
                // Unlikely but okay
                Pair(defaultResult, Result.success(false))
            }
        } catch (e: Throwable) {
            logcat(LogPriority.ERROR, e) { "Failed to initialize the player" }
            Pair(defaultResult, Result.failure(e))
        }
    }

    private suspend fun resolveAudioTarget(anime: Anime): AudioLanguageTarget? {
        return try {
            getAnimeAudioLanguage.await(anime)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Could not resolve the audio language of ${anime.title}" }
            null
        }
    }

    suspend fun prepareNetworkStream(request: NetworkStreamRequest) {
        cancelHosterVideoLinksJob()
        fallbackSearch.cancel()
        isNetworkStreamSession = true
        playbackQueue = emptyList()
        audioTarget = null
        isLoading.update { false }
        updateIsLoadingEpisode(false)
        updateIsLoadingHosters(false)

        val fallbackTitle = request.title.ifBlank { request.url }
        val anime = Anime.create().copy(
            id = NETWORK_STREAM_ANIME_ID,
            source = NetworkStreamSource.id,
            ogTitle = fallbackTitle,
        )
        val episode = EpisodeImpl().apply {
            id = NETWORK_STREAM_EPISODE_ID
            anime_id = NETWORK_STREAM_ANIME_ID
            url = request.url
            name = fallbackTitle
            episode_number = 1f
            date_upload = System.currentTimeMillis()
        }

        val video = request.toVideo()
        val hoster = Hoster(
            hosterUrl = request.url,
            hosterName = Hoster.NO_HOSTER_LIST,
            videoList = listOf(video),
        )

        currentHosterList = listOf(hoster)
        qualityIndex = Pair(0, 0)
        episodeId = -1L
        episodePosition = 0L

        animeTitle.update { fallbackTitle }
        mediaTitle.update { fallbackTitle }
        _currentAnime.update { anime }
        _currentEpisode.update { episode }
        _currentPlaylist.update { listOf(episode) }
        _currentSource.update { NetworkStreamSource }
        _isEpisodeOnline.update { true }
        updateHasNextEpisode(false)
        updateHasPreviousEpisode(false)

        _hosterList.update { currentHosterList ?: emptyList() }
        _hosterExpandedList.update { listOf(true) }
        _hosterState.update {
            listOf(
                HosterState.Ready(
                    name = hoster.hosterName,
                    videoList = listOf(video),
                    videoState = listOf(Video.State.READY),
                ),
            )
        }
        _selectedHosterVideoIndex.update { Pair(0, 0) }
        _currentVideo.update { video }

        eventChannel.trySend(Event.SetVideo(video))
    }

    private fun updateEpisode(episode: Episode) {
        episodeCompletion.onEpisodeLoaded(episode.id)
        mediaTitle.update { _ -> episode.name }
        _isEpisodeOnline.update { _ -> isEpisodeOnline() == true }
        mpv.setPropertyDouble("user-data/current-anime/episode-number", episode.episode_number.toDouble())
    }

    private var hasTrackers: Boolean = false
    private val checkTrackers: (Anime) -> Unit = { anime ->
        val tracks = runBlocking { getTracks.await(anime.id) }
        hasTrackers = tracks.isNotEmpty()
    }

    private var getHosterVideoLinksJob: Job? = null

    fun cancelHosterVideoLinksJob() {
        getHosterVideoLinksJob?.cancel()
    }

    /**
     * Extracts the hosters' videos and starts playback as soon as possible.
     *
     * Hosters are extracted in priority order, [EXTRACTION_PERMITS] at a time, and playback starts
     * with the first one that has a playable video once all hosters before it have settled. When
     * autoplaying, no more hosters are extracted once that many are loading or have a playable
     * video; the rest stay pending until a fallback needs them or the qualities sheet is opened.
     * [hosterIndex] and [videoIndex] select a specific video (e.g. picked in the episode options
     * dialog), or are `-1` to let the order decide. With [autoPlay] off the list is only loaded,
     * leaving the current playback untouched.
     */
    fun loadHosters(
        source: AnimeSource,
        hosterList: List<Hoster>,
        hosterIndex: Int,
        videoIndex: Int,
        autoPlay: Boolean = true,
    ) {
        // The previous list's indices must not be loaded into this one; the job fills them again.
        pendingHosters.clear()
        _hosterList.update { _ -> hosterList }
        _hosterExpandedList.update { _ ->
            List(hosterList.size) { true }
        }

        getHosterVideoLinksJob?.cancel()
        getHosterVideoLinksJob = viewModelScope.launchIO {
            // Read here, the saved videos are on disk.
            val requestedVideo = (hosterIndex to videoIndex).takeIf { hosterIndex != -1 }
                ?: lastPlayedVideo(source, hosterList).takeIf { autoPlay }
            _hosterState.update { _ -> hosterList.map(::initialHosterState) }
            cachedHosterIndices.clear()
            cachedHosterIndices.addAll(
                // Videos sent with the hoster list may be as old as the cached list.
                hosterList.indices.filter {
                    hosterList[it].videoList != null || EpisodeLoader.hasCachedVideos(context, hosterList[it], source)
                },
            )
            val requestedHosterIdx = requestedVideo?.first
                ?.takeIf { _hosterState.value.getOrNull(it) is HosterState.Idle }
            pendingHosters.reset(
                hosterList,
                hosterList.indices.filter {
                    _hosterState.value[it] is HosterState.Idle &&
                        (!hosterList[it].lazy || it == requestedHosterIdx)
                },
            )
            // A channel hands out hosters in priority order; launching one coroutine per hoster
            // wouldn't, as they race for the permits. A hoster picked by the user goes first.
            val hosterQueue = Channel<Int>(Channel.UNLIMITED)
            pendingHosters.indicesFor(hosterList).sortedBy { if (it == requestedHosterIdx) -1 else it }
                .forEach { hosterQueue.trySend(it) }
            hosterQueue.close()

            try {
                coroutineScope {
                    List(EXTRACTION_PERMITS) {
                        async {
                            for (hosterIdx in hosterQueue) {
                                if (autoPlay && hasEnoughCandidates()) continue
                                loadPendingHoster(source, hosterList, hosterIdx)
                                // Before taking the next hoster, so it sees whether playback started.
                                if (autoPlay) startPlaybackIfReady(source, requestedVideo)
                            }
                        }
                    }.awaitAll()
                    // Covers hosters that were already loaded and lists where nothing is playable.
                    if (autoPlay) startPlaybackIfReady(source, requestedVideo)
                }
            } catch (e: CancellationException) {
                hosterStateWriter.replace(hosterList, hosterList.map { HosterState.Idle(it.hosterName) })
                throw e
            }
        }
    }

    fun setIsStopped(value: Boolean) {
        _isStopped.update { _ -> value }
    }

    private fun initialHosterState(hoster: Hoster): HosterState {
        val videoList = hoster.videoList
        return when {
            hoster.lazy || videoList == null -> HosterState.Idle(hoster.hosterName)
            else -> HosterState.Ready(hoster.hosterName, videoList, List(videoList.size) { Video.State.QUEUE })
        }
    }

    private val videoSelectionMutex = Mutex()

    // Hosters not extracted yet, waiting for their turn or left for later; see [loadHosters].
    private val pendingHosters = PendingHosters()

    // Loading hosters count too: they are likely to end up playable.
    private fun hasEnoughCandidates(): Boolean {
        val candidates = _hosterState.value.count { state ->
            state is HosterState.Loading ||
                (
                    state is HosterState.Ready &&
                        state.videoState.any { it == Video.State.QUEUE || it == Video.State.READY }
                    )
        }
        return candidates >= EXTRACTION_PERMITS
    }

    /**
     * Extracts the first pending hoster in priority order.
     *
     * @return false if there was no pending hoster left.
     */
    private suspend fun loadNextPendingHoster(source: AnimeSource): Boolean {
        val hosters = hosterList.value
        val hosterIdx = pendingHosters.firstFor(hosters) ?: return false
        loadPendingHoster(source, hosters, hosterIdx)
        return true
    }

    // [hosters] is the list [source] belongs to, captured when the extraction was launched: the
    // claim is refused if the episode changed since, instead of reading the new list.
    private suspend fun loadPendingHoster(source: AnimeSource, hosters: List<Hoster>, hosterIdx: Int) {
        // Claiming makes this the only extraction of the hoster.
        if (!pendingHosters.claim(hosters, hosterIdx)) return
        val hoster = hosters.getOrNull(hosterIdx) ?: return
        if (!hosterStateWriter.updateAt(hosters, hosterIdx, HosterState.Loading(hoster.hosterName))) return
        val hosterState = EpisodeLoader.loadHosterVideos(context, source, hoster)
        if (!hosterStateWriter.updateAt(hosters, hosterIdx, hosterState)) return
        restoreSelection(hosterIdx)
    }

    // A list reloaded under a playing video loses its indices; the video is marked again once
    // its hoster is loaded, so the sheet keeps showing what is playing.
    private var selectionToRestore: LastPlayedVideo? = null

    private fun restoreSelection(hosterIdx: Int) {
        val target = selectionToRestore ?: return
        val hoster = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return
        if (hoster.name != target.hosterName) return
        val videoIdx = hoster.videoList.indexOfFirst { it.videoTitle == target.videoTitle }
        if (videoIdx == -1) return
        selectionToRestore = null
        _selectedHosterVideoIndex.compareAndSet(Pair(-1, -1), Pair(hosterIdx, videoIdx))
    }

    private fun selectedVideo(): LastPlayedVideo? {
        val (hosterIdx, videoIdx) = _selectedHosterVideoIndex.value
        val hoster = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return null
        val video = hoster.videoList.getOrNull(videoIdx) ?: return null
        return LastPlayedVideo(hoster.name, video.videoTitle)
    }

    private fun loadAllPendingHosters() {
        val source = currentSource.value ?: return
        val hosters = hosterList.value
        pendingHosters.indicesFor(hosters).forEach { hosterIdx ->
            viewModelScope.launchIO { loadPendingHoster(source, hosters, hosterIdx) }
        }
    }

    // Hosters whose videos came from the cache. Their links may have expired, so on a playback
    // error they get one fresh extraction before moving on to the next hoster.
    private val cachedHosterIndices = ConcurrentHashMap.newKeySet<Int>()

    // The video is matched by title once its hoster is loaded, since indices change between loads.
    // A hoster disabled since then is left to the usual order.
    private fun lastPlayedVideo(source: AnimeSource, hosterList: List<Hoster>): Pair<Int, Int>? {
        // Incognito mode neither saves nor uses the remembered videos.
        if (incognitoMode || !playerPreferences.rememberLastVideo().get()) return null
        val episodeUrl = currentEpisode.value?.url ?: return null
        val lastPlayed = LastPlayedVideoStore.shared(context).get(source.id, episodeUrl) ?: return null
        val hosterIdx = hosterList.indexOfFirst { it.hosterName == lastPlayed.hosterName && !it.lazy }
        if (hosterIdx == -1) return null
        rememberedVideoTitle = lastPlayed.videoTitle
        return hosterIdx to REMEMBERED_VIDEO
    }

    private var rememberedVideoTitle: String? = null

    private fun resolveRememberedVideo(requested: Pair<Int, Int>): Pair<Int, Int> {
        if (requested.second != REMEMBERED_VIDEO) return requested
        val hoster = _hosterState.value.getOrNull(requested.first) as? HosterState.Ready ?: return requested
        return requested.first to hoster.videoList.indexOfFirst { it.videoTitle == rememberedVideoTitle }
    }

    private suspend fun startPlaybackIfReady(source: AnimeSource, requestedVideo: Pair<Int, Int>?) {
        videoSelectionMutex.withLock {
            if (_selectedHosterVideoIndex.value.first != -1) return
            if (requestedVideo != null && isHosterUnsettled(requestedVideo.first)) return

            val next = requestedVideo?.let(::resolveRememberedVideo)?.takeIf { isPlayable(it) }
                ?: HosterLoader.selectNextInOrder(_hosterState.value)
                ?: return
            playInOrder(source, next)
        }
    }

    // The video picked by the user is waited for; only once its hoster fails does the order decide.
    // An idle hoster counts as unsettled since loadHosters always queues the requested one.
    private fun isHosterUnsettled(hosterIdx: Int): Boolean {
        val state = _hosterState.value.getOrNull(hosterIdx)
        return state is HosterState.Loading || state is HosterState.Idle
    }

    private fun isPlayable(index: Pair<Int, Int>): Boolean {
        val hoster = _hosterState.value.getOrNull(index.first) as? HosterState.Ready ?: return false
        return hoster.videoState.getOrNull(index.second) == Video.State.QUEUE
    }

    /**
     * Plays the video at [start], falling back to the next one in hoster order every time a video
     * can't be resolved, and extracting pending hosters when nothing else is left. Stops early
     * when the next candidate depends on a hoster still loading; that hoster resumes the search
     * once it finishes.
     */
    private suspend fun returnToVideoBeforeManualPick(source: AnimeSource): Boolean {
        val (hosterIdx, videoIdx) = videoBeforeManualPick ?: return false
        videoBeforeManualPick = null
        val state = _hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready ?: return false
        if (state.videoState.getOrNull(videoIdx) != Video.State.READY) return false
        return loadVideo(source, hosterIdx, videoIdx)
    }

    private suspend fun playInOrder(source: AnimeSource, start: Pair<Int, Int>) {
        var next: Pair<Int, Int>? = start
        while (next != null) {
            if (next.first == -1) {
                if (!loadNextPendingHoster(source)) return onNoAvailableVideos()
            } else if (loadVideo(source, next.first, next.second)) {
                return
            }
            next = HosterLoader.selectNextInOrder(_hosterState.value)
        }
    }

    // The episode whose links were already loaded again because none of them worked
    private var linksReloadedEpisodeId: Long? = null

    private var reloadHostersJob: Job? = null

    /**
     * No video of the episode is left to try on the current source. The anime's own source is asked
     * for fresh links once; after that, its fallback sources may have the episode.
     */
    private fun onNoAvailableVideos() {
        val episodeId = currentEpisode.value?.id
        val onOwnSource = currentSource.value?.id == currentAnime.value?.source
        if (episodeId != null && onOwnSource && linksReloadedEpisodeId != episodeId &&
            playerPreferences.reloadLinksWhenNoneWork().get()
        ) {
            // What "Reload without cache" does: a busy site can answer without servers, or the
            // cached links can all be stale, and asking again moments later works.
            linksReloadedEpisodeId = episodeId
            logcat(LogPriority.WARN) { "No video of episode $episodeId works, loading its links again" }
            reloadHosters(useCache = false)
            return
        }
        fallbackSearch.start { handOff ->
            playFromFallbackSource(handOff, Event.ShowToast(context.stringResource(TLMR.strings.no_working_video)))
        }
    }

    /**
     * Looks for the current episode on the anime's fallback sources when its own hosters couldn't
     * be listed, and plays it from the first one that has it; otherwise sends [whenUnavailable].
     * Replaces a search still running.
     */
    fun playFromFallbackSource(whenUnavailable: Event) {
        fallbackSearch.start(restart = true) { handOff -> playFromFallbackSource(handOff, whenUnavailable) }
    }

    private val fallbackSearch = FallbackSearch(viewModelScope)

    // The sources tried for the current episode, its own included.
    private val crossSourceTried = ConcurrentHashMap.newKeySet<Long>()

    // What was last found on a fallback source, with the id of the episode it was found for
    @Volatile
    private var fallbackEpisode: Pair<Long, CrossSourceFallback.FallbackEpisode>? = null

    /**
     * Plays the current episode from the next of the anime's fallback sources that has it (see
     * [CrossSourceFallback]), after no video of it worked on the current source or its hosters
     * couldn't be listed. The player stays open; the episode and its progress stay the anime's own.
     * When no fallback source has it, [whenUnavailable] is sent.
     */
    private suspend fun playFromFallbackSource(handOff: () -> Unit, whenUnavailable: Event) {
        if (!findAndPlayFallbackSource(handOff)) {
            updateIsLoadingEpisode(false)
            eventChannel.send(whenUnavailable)
        }
    }

    private suspend fun findAndPlayFallbackSource(handOff: () -> Unit): Boolean {
        if (isNetworkStreamSession) return false
        // A queue of downloads never plays from the internet
        if (playbackQueue.isNotEmpty() && queueDownloadsOnly) return false
        val anime = currentAnime.value ?: return false
        val episode = currentEpisode.value?.toDomainEpisode() ?: return false
        val failedSource = currentSource.value ?: return false
        crossSourceTried += anime.source
        crossSourceTried += failedSource.id

        updateIsLoadingEpisode(true)
        // A source passed over isn't searched or asked about again for this episode
        val found = crossSourceFallback.find(
            anime = anime,
            episode = episode,
            excludedSourceIds = crossSourceTried.toSet(),
            ask = ::askFallbackMatch,
            onSkip = { source, _ -> crossSourceTried += source.id },
        ) ?: return false
        // The search can take a while and wait on the user; the player may have moved on
        if (currentEpisode.value?.id != episode.id) throw CancellationException("The episode changed")
        crossSourceTried += found.source.id

        logcat(LogPriority.WARN) {
            "${anime.title} - ${episode.name}: no working video on ${failedSource.name}, playing from " +
                "${found.source.name} ('${found.entryTitle}')"
        }
        eventChannel.trySend(
            Event.ShowToast(
                context.stringResource(TLMR.strings.player_cross_source_fallback, failedSource.name, found.source.name),
            ),
        )
        // The previous source's extraction may still be winding down; it must not overwrite the new list.
        getHosterVideoLinksJob?.cancelAndJoin()
        fallbackEpisode = episode.id to found
        _currentSource.update { _ -> found.source }
        currentHosterList = found.hosters
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        // From here on, failures are the fallback source's and may move on to the next one
        handOff()
        loadHosters(found.source, found.hosters, hosterIndex = -1, videoIndex = -1)
        return true
    }

    // Asks the user which entry on a fallback source is the anime.
    private suspend fun askFallbackMatch(
        question: CrossSourceFallback.MatchQuestion,
    ): CrossSourceFallback.MatchAnswer {
        val answer = CompletableDeferred<CrossSourceFallback.MatchAnswer>()
        fun reply(value: CrossSourceFallback.MatchAnswer) {
            answer.complete(value)
            showDialog(Dialogs.None)
        }
        showDialog(
            Dialogs.CrossSourceMatch(
                sourceName = question.source.name,
                animeTitle = question.animeTitle,
                candidates = question.candidates.map { Dialogs.CrossSourceMatch.Candidate(it.title, it.thumbnail_url) },
                onPick = { index -> reply(CrossSourceFallback.MatchAnswer.Picked(question.candidates[index])) },
                onNotOnSource = { reply(CrossSourceFallback.MatchAnswer.NotOnSource) },
                onDismissRequest = { reply(CrossSourceFallback.MatchAnswer.Skip) },
            ),
        )
        return try {
            answer.await()
        } finally {
            // Cancelled (episode changed, player closed) while the dialog was up
            if (!answer.isCompleted && dialogShown.value is Dialogs.CrossSourceMatch) showDialog(Dialogs.None)
        }
    }

    /**
     * Resolves and plays a video, marking it in the hoster state.
     *
     * @return false if the video couldn't be resolved, in which case it's marked as failed and
     * the previous selection is restored.
     */
    // Where the next video starts when it replaces the same episode's video mid playback
    private var startPositionOverride: Long? = null

    private suspend fun loadVideo(source: AnimeSource?, hosterIndex: Int, videoIndex: Int): Boolean {
        val hosterState = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return false
        val video = hosterState.videoList.getOrNull(videoIndex) ?: return false
        val isResolved = hosterState.videoState[videoIndex] == Video.State.READY
        updateIsLoadingEpisode(true)

        val oldSelectedIndex = _selectedHosterVideoIndex.value
        _selectedHosterVideoIndex.update { _ -> Pair(hosterIndex, videoIndex) }
        updateVideoState(hosterIndex, videoIndex, video, Video.State.LOAD_VIDEO)

        // Pause until everything has loaded
        updatePausedState()
        pause()

        val resolvedVideo = if (isResolved) video else HosterLoader.getResolvedVideo(source, video)

        if (resolvedVideo == null || resolvedVideo.videoUrl.isEmpty()) {
            updateVideoState(hosterIndex, videoIndex, video, Video.State.ERROR)
            _selectedHosterVideoIndex.update { _ -> oldSelectedIndex }
            return false
        }

        updateVideoState(hosterIndex, videoIndex, resolvedVideo, Video.State.READY)
        _currentVideo.update { _ -> resolvedVideo }

        qualityIndex = Pair(hosterIndex, videoIndex)

        thumbnailJob?.cancel()
        thumbnailJob = viewModelScope.launchIO {
            // Seek previews often come from the video's host, which may rate limit the video itself
            // if both are asked for while it opens.
            isLoadingEpisode.first { !it }
            if (currentVideo.value === resolvedVideo) loadThumbnails(resolvedVideo, source)
        }

        eventChannel.trySend(Event.SetVideo(resolvedVideo, startPositionOverride))
        startPositionOverride = null
        return true
    }

    fun updateVideo(video: Video) {
        _currentVideo.update { _ -> video }
    }

    /** Key under which the video cache stores [video], stable when its URL changes. */
    fun videoCacheKey(video: Video): String? {
        val source = currentSource.value as? AnimeHttpSource ?: return null
        val episodeUrl = currentEpisode.value?.url ?: return null
        val hoster = _hosterState.value.getOrNull(_selectedHosterVideoIndex.value.first) ?: return null
        return VideoCacheProxy.cacheKey(source.id, episodeUrl, hoster.name, video.videoTitle)
    }

    /**
     * When the video cache gets full while [playingKey] plays, it frees the episode's other servers
     * first and then the other episodes of the playlist, keeping the next one that may be preloaded.
     */
    fun preferEvictingOtherVideos(playingKey: String) {
        val source = currentSource.value as? AnimeHttpSource ?: return
        val episodeUrl = currentEpisode.value?.url ?: return
        val nextEpisodeId = getAdjacentEpisodeId(previous = false)
        val otherEpisodeUrls = currentPlaylist.value
            .filter { it.url != episodeUrl && it.id != nextEpisodeId }
            .map { it.url }
        VideoCacheProxy.preferEvictingOtherVideos(context, source.id, episodeUrl, playingKey, otherEpisodeUrls)
    }

    /** Stores whether the video playing now is vertical, so the next start can open in the right orientation. */
    fun rememberVideoShape(vertical: Boolean) {
        if (incognitoMode) return
        val anime = currentAnime.value ?: return
        viewModelScope.launchIO { VerticalVideoMemory.shared(context).remember(anime.id, anime.source, vertical) }
    }

    /** Called once mpv opened the current video, which is then remembered for the episode. */
    fun onFileLoaded() {
        videoZoom.reset()
        videoBeforeManualPick = null
        if (incognitoMode || !playerPreferences.rememberLastVideo().get()) return
        val source = currentSource.value as? AnimeHttpSource ?: return
        // A fallback source's video can't be picked again from the episode's own hosters
        if (source.id != currentAnime.value?.source) return
        val episodeUrl = currentEpisode.value?.url ?: return
        val video = selectedVideo() ?: return
        LastPlayedVideoStore.shared(context).put(source.id, episodeUrl, video)
    }

    // Reads the latest state inside the update: hosters finish loading concurrently, so a snapshot
    // taken earlier would overwrite their results.
    private fun updateVideoState(hosterIndex: Int, videoIndex: Int, video: Video, state: Video.State) {
        _hosterState.update { states ->
            val hoster = states.getOrNull(hosterIndex) as? HosterState.Ready ?: return@update states
            states.toMutableList().apply {
                this[hosterIndex] = hoster.getChangedAt(videoIndex, video, state)
            }
        }
    }

    private var thumbnailJob: Job? = null

    // The video that was playing when the user picked another one, to go back to if the pick fails
    @Volatile
    private var videoBeforeManualPick: Pair<Int, Int>? = null

    private var failedVideoReload: Job? = null

    // Failed videos whose link is being checked, by hoster and video index. The same indices belong
    // to other videos once the episode changes, so the video is compared too.
    private val checkedVideos = ConcurrentHashMap<Pair<Int, Int>, Video>()

    /**
     * Identifies the video currently handed to mpv. A broken HLS playlist makes mpv retry every
     * segment as a separate file, so a single failure arrives as a burst of errors that may still
     * be delivered after the next video was loaded.
     */
    @Volatile
    var playbackId = 0
        private set
    private var failedPlaybackId = -1

    /**
     * Called by the activity right before it hands a video to mpv, so errors reported for the
     * previous file can be told apart from the new one.
     *
     * @return the [playbackId] of the new video.
     */
    fun onVideoHandedToPlayer(): Int = synchronized(stallDetector) {
        stallWatchdogJob?.cancel()
        // Before mpv gets the file, so its first playback restart is never missed
        stallDetector.start()
        earlyEndDetector.start()
        ++playbackId
    }

    /** Kept here because mpv outlives the activity, which can be recreated while a video is still opening. */
    val startSeekPrecision = StartSeekPrecision()

    // Guarded by stallDetector: videos are handed to mpv from the main and IO threads.
    private var stallWatchdogJob: Job? = null
    private val stallDetector = PlaybackStallDetector(STALL_TIMEOUT_SECONDS)
    private val earlyEndDetector = PlaybackEarlyEndDetector()

    /**
     * Watches the video handed to mpv as [playbackId]. A dead stream doesn't always end with an
     * error: mpv can keep waiting for data while the player sits at the start. A video that shows
     * no playback progress for [STALL_TIMEOUT_SECONDS] is stopped and handled like a playback
     * error.
     */
    fun startStallWatchdog(playbackId: Int) {
        if (!playerPreferences.switchOnFailure().get()) return
        synchronized(stallDetector) {
            // A newer video was handed to mpv in the meantime
            if (playbackId != this.playbackId) return
            stallWatchdogJob?.cancel()
            stallWatchdogJob = viewModelScope.launch {
                while (stallDetector.isActive) {
                    delay(1.seconds)
                    // The player pauses itself while a video loads; only a pause after that is the user's
                    val pausedByUser = (paused.value && !isLoadingEpisode.value) || isCasting.value
                    if (stallDetector.tick(pausedByUser)) {
                        eventChannel.trySend(Event.StopPlayback(playbackId))
                        onPlaybackError(
                            playbackId,
                            context.stringResource(TLMR.strings.player_video_stalled, STALL_TIMEOUT_SECONDS),
                        )
                    }
                }
            }
        }
    }

    private fun stopStallWatchdog() {
        synchronized(stallDetector) {
            stallWatchdogJob?.cancel()
            stallDetector.stop()
        }
    }

    /** The player went to the background (not picture-in-picture), where mpv is paused. */
    fun suspendStallWatchdog() {
        stallDetector.suspend()
    }

    fun resumeStallWatchdog() {
        stallDetector.resume()
    }

    /** mpv is still opening the current video and received part of it, such as an HLS playlist. */
    fun onLoadingProgress() {
        stallDetector.onLoadingProgress()
    }

    /** mpv is ready to play the video handed to it as [playbackId] from [position], after loading it or a seek. */
    fun onPlaybackRestart(playbackId: Int, position: Float, duration: Float) {
        if (playbackId != this.playbackId) return
        stallDetector.onPlaybackRestart(position)
        earlyEndDetector.onPlaybackRestart(position, duration)
    }

    /** The video just handed to mpv starts playing from [seconds]. */
    fun onVideoStartSet(seconds: Float) {
        earlyEndDetector.onStartPosition(seconds)
    }

    /**
     * mpv reached the end of the video handed to it as [playbackId]. An end that came long before
     * the video's duration is a broken stream: it's handled as a playback error instead of
     * finishing the episode.
     *
     * @return whether the end was handled as an error.
     */
    fun onEndOfFile(playbackId: Int): Boolean {
        if (playbackId != this.playbackId || !playerPreferences.treatEarlyEndAsError().get()) return false
        if (!earlyEndDetector.endedEarly(duration.value)) return false
        // mpv pauses at the end of a file (keep-open), and the next video it loads would stay paused.
        if (playerPreferences.switchOnFailure().get()) unpause()
        onPlaybackError(playbackId, context.stringResource(TLMR.strings.player_video_ended_early))
        return true
    }

    /**
     * Called when mpv fails to open or play a video. Only the first error of the current video is
     * handled: it's marked as failed, its cached links are dropped and, if enabled, playback
     * continues with the next video in order.
     */
    fun onPlaybackError(playbackId: Int, message: String) {
        if (playbackId != this.playbackId || playbackId == failedPlaybackId) return
        failedPlaybackId = playbackId
        stopStallWatchdog()
        eventChannel.trySend(Event.ShowToast(message))

        val (hosterIdx, videoIdx) = _selectedHosterVideoIndex.value
        val source = currentSource.value ?: return
        val hosters = hosterList.value
        val failedEpisode = currentEpisode.value
        val failedVideo = (_hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready)
            ?.videoList?.getOrNull(videoIdx)

        // Nothing is selected when the list was reloaded under a video that was already playing.
        if (failedVideo != null) {
            updateVideoState(hosterIdx, videoIdx, failedVideo, Video.State.ERROR)
            hosters.getOrNull(hosterIdx)?.let { EpisodeLoader.invalidateCache(context, it, source) }
        }
        if (failedVideo != null && HosterLoader.failsWholeHoster(message)) {
            (_hosterState.value.getOrNull(hosterIdx) as? HosterState.Ready)?.let { state ->
                _hosterState.updateAt(hosterIdx, HosterLoader.withUntriedFailed(state))
            }
        }

        if (!playerPreferences.switchOnFailure().get()) {
            updateIsLoadingEpisode(false)
            setIsStopped(true)
            return
        }

        viewModelScope.launchIO {
            videoSelectionMutex.withLock {
                // Another episode may have opened while this waited, and it picks its own video.
                if (currentEpisode.value?.id != failedEpisode?.id) return@launchIO
                _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
                val freshLinksMayHelp = !HosterLoader.isRateLimited(message)
                if (failedVideo != null && cachedHosterIndices.remove(hosterIdx) && freshLinksMayHelp) {
                    if (retryWithFreshLinks(source, failedEpisode, hosters, hosterIdx, failedVideo)) return@launchIO
                    if (currentEpisode.value?.id != failedEpisode?.id) return@launchIO
                }
                if (returnToVideoBeforeManualPick(source)) return@launchIO
                val next = HosterLoader.selectNextInOrder(_hosterState.value) ?: return@launchIO
                if (next.first != -1) {
                    val nextName = _hosterState.value[next.first].name
                    eventChannel.trySend(
                        Event.ShowToast(context.stringResource(AYMR.strings.player_hoster_switching, nextName)),
                    )
                }
                playInOrder(source, next)
            }
        }
    }

    /** @param episode the one [failedVideo] failed in, read with its [hosters] before waiting for anything. */
    private suspend fun retryWithFreshLinks(
        source: AnimeSource,
        episode: Episode?,
        hosters: List<Hoster>,
        hosterIdx: Int,
        failedVideo: Video,
    ): Boolean {
        val refreshed = freshLinkLoader.reload(
            episodeId = episode?.id,
            hosters = hosters,
            index = hosterIdx,
            refetch = { refetchedHoster(source, episode, it) },
            extract = { EpisodeLoader.loadHosterVideos(context, source, it, force = true, useCache = false) },
        ) ?: return false

        val videoIdx = (refreshed as? HosterState.Ready)
            ?.videoList?.indexOfFirst { it.videoTitle == failedVideo.videoTitle }
            ?: -1
        return videoIdx != -1 && loadVideo(source, hosterIdx, videoIdx)
    }

    // Videos sent with the hosters only get new links by fetching the episode's hosters again.
    private suspend fun refetchedHoster(source: AnimeSource, episode: Episode?, hoster: Hoster): Hoster? {
        val domainEpisode = episode?.toDomainEpisode() ?: return null
        val anime = currentAnime.value ?: return null
        return try {
            val hosters = if (source is AnimeHttpSource && source.id != anime.source) {
                val (episodeId, found) = fallbackEpisode ?: return null
                if (episodeId != domainEpisode.id || found.source.id != source.id) return null
                found.episodes.flatMap { EpisodeLoader.getHosters(context, it, source, useCache = false) }
            } else {
                EpisodeLoader.getHosters(context, domainEpisode, anime, source, useCache = false)
            }
            hosters.firstOrNull { it.hosterName == hoster.hosterName }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to fetch new links of ${hoster.hosterName}" }
            null
        }
    }

    /**
     * Fetches the hosters of the current episode again, bypassing the cache.
     */
    fun reloadHostersWithoutCache() {
        reloadHosters(useCache = false)
    }

    /**
     * Saves the hoster order and the disabled hosters picked in the qualities sheet and applies
     * them to the current episode. Hosters of other episodes and sources keep their saved order.
     *
     * @param hosterNames every hoster name of the episode, highest priority first.
     */
    fun updateHosterPriority(choice: PriorityChoice) {
        // Variant orders are saved by the editor; reloading from the cache sorts the videos again with them.
        if (choice.hosters.isNotEmpty()) {
            saveMergedPriority(
                playerPreferences.hosterPriority(),
                playerPreferences.disabledHosters(),
                choice.hosters,
                choice.disabledHosters,
            )
        }
        if (choice.options.isNotEmpty()) {
            saveMergedPriority(
                playerPreferences.videoOptionPriority(),
                playerPreferences.disabledVideoOptions(),
                choice.options,
                choice.disabledOptions,
            )
        }
        reloadHosters(useCache = true)
    }

    // Names of other episodes and sources keep their saved place
    private fun saveMergedPriority(
        priority: Preference<String>,
        disabled: Preference<String>,
        episodeNames: List<String>,
        episodeDisabled: Set<String>,
    ) {
        val savedOrder = HosterPriority.parseNames(priority.get())
        val savedDisabled = HosterPriority.parseNames(disabled.get())
        priority.set(HosterPriority.joinNames(HosterPriority.mergeOrder(savedOrder, episodeNames)))
        disabled.set(
            HosterPriority.joinNames(HosterPriority.mergeDisabled(savedDisabled, episodeNames, episodeDisabled)),
        )
    }

    // A video that is playing fine keeps playing; otherwise the first working video of the new
    // list is started.
    private fun reloadHosters(useCache: Boolean) {
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        // Starts over from the anime's own source when playing from a fallback source
        fallbackSearch.cancel()
        val source = sourceManager.getOrStub(anime.source)
        val keepPlayback = currentVideo.value != null && !isLoadingEpisode.value
        selectionToRestore = if (keepPlayback && currentSource.value?.id == source.id) selectedVideo() else null

        if (!useCache) EpisodeLoader.invalidateCache(context, episode, source)
        cancelHosterVideoLinksJob()
        updateIsLoadingHosters(true)

        reloadHostersJob?.cancel()
        reloadHostersJob = viewModelScope.launchIO {
            val hosters = try {
                EpisodeLoader.getHosters(context, episode, anime, source, useCache = useCache)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Error reloading hosters" }
                emptyList()
            }
            // The list can arrive after the player moved to another episode.
            if (currentEpisode.value?.id != episode.id) return@launchIO
            updateIsLoadingHosters(false)

            val noHosters = Event.ShowToast(context.stringResource(AYMR.strings.no_hosters))
            if (hosters.isEmpty() && keepPlayback) {
                eventChannel.trySend(noHosters)
                return@launchIO
            }

            // Not before: the list of a fallback source stays in use until the new one replaces it
            fallbackSearch.cancel()
            crossSourceTried.clear()
            _currentSource.update { _ -> source }
            if (hosters.isEmpty()) {
                playFromFallbackSource(noHosters)
                return@launchIO
            }

            currentHosterList = hosters
            // Indices of the old list don't apply to the new one.
            _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
            loadHosters(source, hosters, hosterIndex = -1, videoIndex = -1, autoPlay = !keepPlayback)
        }
    }

    fun onVideoClicked(hosterIndex: Int, videoIndex: Int) {
        val hosters = hosterList.value
        val hosterState = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return
        val video = hosterState.videoList.getOrNull(videoIndex) ?: return
        val videoState = hosterState.videoState[videoIndex]
        if (videoState == Video.State.LOAD_VIDEO && failedVideoReload?.isActive == true) return
        if (checkedVideos[hosterIndex to videoIndex] === video) return
        failedVideoReload?.cancel()

        val playing = _selectedHosterVideoIndex.value
        videoBeforeManualPick = playing.takeIf {
            it.first != -1 && it != hosterIndex to videoIndex && !isLoadingEpisode.value
        }

        val source = currentSource.value
        if (videoState == Video.State.ERROR && source != null) {
            val episode = currentEpisode.value
            failedVideoReload = viewModelScope.launchIO {
                reloadFailedVideo(source, episode, hosters, hosterIndex, videoIndex, video)
            }
            return
        }

        viewModelScope.launchIO {
            val success = loadVideo(source, hosterIndex, videoIndex)
            if (success) {
                if (sheetShown.value == Sheets.QualityTracks) {
                    dismissSheet()
                }
            } else {
                updateIsLoadingEpisode(false)
            }
        }
    }

    // The link that failed has often expired, so playing it again would only fail the same way.
    private suspend fun reloadFailedVideo(
        source: AnimeSource,
        episode: Episode?,
        hosters: List<Hoster>,
        hosterIndex: Int,
        videoIndex: Int,
        video: Video,
    ) {
        if (currentEpisode.value?.id != episode?.id || !hosterStateWriter.isCurrent(hosters)) return
        updateVideoState(hosterIndex, videoIndex, video, Video.State.LOAD_VIDEO)
        val reloaded = try {
            videoSelectionMutex.withLock { retryWithFreshLinks(source, episode, hosters, hosterIndex, video) }
        } finally {
            val current = (_hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready)
            if (current?.videoList?.getOrNull(videoIndex) === video &&
                current.videoState[videoIndex] == Video.State.LOAD_VIDEO
            ) {
                updateVideoState(hosterIndex, videoIndex, video, Video.State.ERROR)
            }
        }
        if (reloaded) {
            if (sheetShown.value == Sheets.QualityTracks) dismissSheet()
            return
        }
        if (currentEpisode.value?.id != episode?.id) return
        updateIsLoadingEpisode(false)
        hosters.getOrNull(hosterIndex)?.let { showNoVideosToast(it.hosterName) }
    }

    /**
     * Fetches a new link for a failed video, bypassing the cache, and checks that the host serves
     * it. The current video keeps playing, only the state of the failed one changes.
     */
    fun checkFailedVideo(hosterIndex: Int, videoIndex: Int) {
        val source = currentSource.value as? AnimeHttpSource ?: return
        val episode = currentEpisode.value
        val hoster = hosterList.value.getOrNull(hosterIndex) ?: return
        val hosterState = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return
        val video = hosterState.videoList.getOrNull(videoIndex) ?: return
        if (hosterState.videoState[videoIndex] != Video.State.ERROR) return
        checkedVideos[hosterIndex to videoIndex] = video

        updateVideoState(hosterIndex, videoIndex, video, Video.State.LOAD_VIDEO)
        viewModelScope.launchIO {
            var workingVideo: Video? = null
            try {
                workingVideo = freshWorkingVideo(source, episode, hoster, video.videoTitle)
            } finally {
                checkedVideos.remove(hosterIndex to videoIndex, video)
                val current = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready
                // The hosters may belong to another episode by now
                if (current?.videoList?.getOrNull(videoIndex) === video) {
                    val state = if (workingVideo != null) Video.State.QUEUE else Video.State.ERROR
                    updateVideoState(hosterIndex, videoIndex, workingVideo ?: video, state)
                    val message = if (workingVideo != null) {
                        TLMR.strings.player_link_works
                    } else {
                        TLMR.strings.player_link_still_fails
                    }
                    eventChannel.trySend(Event.ShowToast(context.stringResource(message, hoster.hosterName)))
                }
            }
        }
    }

    private suspend fun freshWorkingVideo(
        source: AnimeHttpSource,
        episode: Episode?,
        cachedHoster: Hoster,
        videoTitle: String,
    ): Video? {
        val hoster = if (cachedHoster.videoList != null) {
            refetchedHoster(source, episode, cachedHoster) ?: return null
        } else {
            cachedHoster
        }
        val refreshed = EpisodeLoader.loadHosterVideos(context, source, hoster, force = true, useCache = false)
        val video = (refreshed as? HosterState.Ready)?.videoList?.firstOrNull { it.videoTitle == videoTitle }
            ?: return null
        return HosterLoader.getResolvedVideo(source, video)?.takeIf { source.client.canOpen(it, source.headers) }
    }

    private fun showNoVideosToast(hosterName: String) {
        val message = context.stringResource(AYMR.strings.no_available_videos)
        eventChannel.trySend(Event.ShowToast("$hosterName: $message"))
    }

    /**
     * Queues the current episode for download using the chosen video instead of letting the
     * downloader pick one.
     */
    fun onVideoDownloadClicked(hosterIndex: Int, videoIndex: Int) {
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val hoster = _hosterState.value.getOrNull(hosterIndex) as? HosterState.Ready ?: return
        val video = hoster.videoList.getOrNull(videoIndex) ?: return
        val source = currentSource.value
        val fallbackSource = (source as? AnimeHttpSource)?.takeIf { it.id != anime.source }

        // The downloader keeps a single download per episode and ignores the episode while it's
        // queued, so a failed download has to leave the queue before another video can be tried.
        val queuedDownload = downloadManager.getQueuedDownloadOrNull(episode.id)
        when {
            queuedDownload?.status == AnimeDownload.State.ERROR -> {
                downloadManager.cancelQueuedDownloads(listOf(queuedDownload))
            }

            queuedDownload != null -> {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.player_download_in_progress)))
                return
            }

            downloadManager.isEpisodeDownloaded(
                episode.name,
                episode.scanlator,
                episode.url,
                anime.title,
                anime.source,
            ) -> {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.player_download_already_done)))
                return
            }
        }

        viewModelScope.launchIO {
            val resolvedVideo = HosterLoader.getResolvedVideo(source, video)
            if (resolvedVideo == null || resolvedVideo.videoUrl.isEmpty()) {
                eventChannel.trySend(Event.ShowToast(context.stringResource(AYMR.strings.no_available_videos)))
                return@launchIO
            }
            downloadManager.downloadEpisodes(
                anime,
                listOf(episode),
                video = resolvedVideo,
                videoLabel = videoLabel(hoster.name, video.videoTitle, fallbackSource?.name),
                videoSource = fallbackSource,
            )
        }
    }

    // Watches the queue, as the download may have been started outside the player or before opening it
    init {
        viewModelScope.launchIO {
            currentEpisode.map { it?.id }.distinctUntilChanged().collectLatest { episodeId ->
                downloadManager.queueState
                    .mapNotNull { queue -> queue.find { it.episode.id == episodeId } }
                    .distinctUntilChanged()
                    .collectLatest { download ->
                        download.statusFlow.first { it == AnimeDownload.State.DOWNLOADED }
                        switchToFinishedDownload()
                    }
            }
        }
    }

    /**
     * Reloads the hoster list so the sheet shows the downloaded file, and moves playback to it if
     * [PlayerPreferences.playFinishedDownload].
     */
    private suspend fun switchToFinishedDownload() {
        if (playerPreferences.playFinishedDownload().get() && currentVideo.value != null) {
            playDownloadedVideo()
        } else {
            reloadHosters(useCache = true)
        }
    }

    private suspend fun playDownloadedVideo() {
        val episode = currentEpisode.value?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        // The download is the anime's own, also when the episode plays from a fallback source
        val source = sourceManager.getOrStub(anime.source)
        val hosters = EpisodeLoader.getHosters(context, episode, anime, source)
        if (hosters.isEmpty() || currentEpisode.value?.id != episode.id) return

        fallbackSearch.cancel()
        cancelHosterVideoLinksJob()
        crossSourceTried.clear()
        _currentSource.update { _ -> source }
        startPositionOverride = (pos.value * 1000).toLong()
        currentHosterList = hosters
        _selectedHosterVideoIndex.update { _ -> Pair(-1, -1) }
        loadHosters(source, hosters, hosterIndex = -1, videoIndex = -1)
    }

    fun cancelEpisodeDownload() {
        val episodeId = currentEpisode.value?.id ?: return
        val download = downloadManager.getQueuedDownloadOrNull(episodeId) ?: return
        downloadManager.cancelQueuedDownloads(listOf(download))
    }

    /** Opens or closes a hoster with videos. One without them is loaded again and played if it gets any. */
    fun onHosterClicked(index: Int) {
        val state = hosterState.value.getOrNull(index) ?: return
        when {
            state.canReload -> reloadHoster(index, play = true)
            state is HosterState.Ready -> _hosterExpandedList.updateAt(index, !_hosterExpandedList.value[index])
        }
    }

    /** Looks for the videos of a hoster that has none, without leaving the current one. */
    fun onHosterReloadClicked(index: Int) {
        if (hosterState.value.getOrNull(index)?.canReload == true) reloadHoster(index, play = false)
    }

    private fun reloadHoster(index: Int, play: Boolean) {
        // Captured together: the episode can change before the extraction starts.
        val source = currentSource.value ?: return
        val hosters = hosterList.value
        val hoster = hosters.getOrNull(index) ?: return
        pendingHosters.remove(index)
        if (!hosterStateWriter.updateAt(hosters, index, HosterState.Loading(hoster.hosterName))) return
        val selectedBefore = selectedHosterVideoIndex.value

        viewModelScope.launchIO {
            if (!hosterStateWriter.isCurrent(hosters)) return@launchIO
            val reloaded = EpisodeLoader.loadHosterVideos(
                context = context,
                source = source,
                hoster = hoster,
                force = true,
                useCache = play,
            )
            if (!hosterStateWriter.updateAt(hosters, index, reloaded)) return@launchIO
            if (reloaded.canReload) {
                showNoVideosToast(hoster.hosterName)
                return@launchIO
            }
            // Another video may have been picked while this hoster was loading
            if (play && selectedHosterVideoIndex.value == selectedBefore) {
                val videos = (reloaded as? HosterState.Ready)?.videoList ?: return@launchIO
                onVideoClicked(index, videos.indexOfFirst { it.preferred }.coerceAtLeast(0))
            }
        }
    }

    suspend fun loadThumbnails(video: Video, source: AnimeSource?) {
        if (source is AnimeHttpSource) {
            try {
                val thumbInfo = source.getVideoThumbnails(video)
                if (thumbInfo != null) {
                    thumbnailInfo.update { _ ->
                        ThumbnailInfo(
                            tileInfo = thumbInfo.tileInfo.sortedBy { it.timeMs },
                            imageTileUrls = thumbInfo.imageTileUrls,
                        )
                    }

                    // Preload first 2 tilemaps
                    thumbInfo.imageTileUrls.take(2).forEachIndexed { index, tileUrl ->
                        val bitmap = source.getImageTile(tileUrl)
                        if (bitmap != null) {
                            thumbnailTileCache[index] = bitmap
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Failed to fetch thumbnails" }
            }
        }
    }

    private fun <T> MutableStateFlow<List<T>>.updateAt(index: Int, newValue: T) {
        this.update { values ->
            values.toMutableList().apply {
                this[index] = newValue
            }
        }
    }

    data class EpisodeLoadResult(
        val hosterList: List<Hoster>?,
        val episodeTitle: String,
        val source: AnimeSource,
    )

    private suspend fun episodeHosters(episode: Episode, anime: Anime, source: AnimeSource): List<Hoster> {
        val item = episode.toDomainEpisode()!!
        return if (playbackQueue.isNotEmpty() && queueDownloadsOnly) {
            withIOContext { EpisodeLoader.getHostersOnDownloaded(context, item, anime, source) }
        } else {
            EpisodeLoader.getHosters(context, item, anime, source)
        }
    }

    suspend fun loadEpisode(episodeId: Long?): EpisodeLoadResult? {
        videoBeforeManualPick = null
        reloadHostersJob?.cancel()
        fallbackSearch.cancel()
        linksReloadedEpisodeId = null
        // Segments listed for the episode being left aren't needed anymore.
        VideoCacheProxy.stopPrefetching()
        val anime = currentAnime.value ?: return null
        val source = sourceManager.getOrStub(anime.source)

        val chosenEpisode = currentPlaylist.value.firstOrNull { ep -> ep.id == episodeId } ?: return null

        currentEpisode.value?.takeIf { it.id != chosenEpisode.id }?.let(::clearVideoCacheIfSeen)
        _currentEpisode.update { _ -> chosenEpisode }
        // The previous episode may have played from a fallback source
        _currentSource.update { _ -> source }
        crossSourceTried.clear()
        updateEpisode(chosenEpisode)

        return withIOContext {
            try {
                val currentEpisode =
                    currentEpisode.value
                        ?: throw ExceptionWithStringResource("No episode loaded", AYMR.strings.no_episode_loaded)
                // Before the hosters: a fallback source may play the episode when they can't be listed
                this@PlayerViewModel.episodeId = currentEpisode.id!!
                currentHosterList = episodeHosters(currentEpisode, anime, source)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                // Keeping the previous list would play the last episode's hosters under this one.
                currentHosterList = null
                logcat(LogPriority.ERROR, e) { e.message ?: "Error getting links" }
            }

            EpisodeLoadResult(
                hosterList = currentHosterList,
                episodeTitle = anime.title + " - " + chosenEpisode.name,
                source = source,
            )
        }
    }

    /**
     * Called every time a second is reached in the player. Used to mark the flag of episode being
     * seen, update tracking services, enqueue downloaded episode deletion and download next episode.
     */
    private fun onSecondReached(position: Int, duration: Int) {
        if (isLoadingEpisode.value) return
        val currentEp = currentEpisode.value ?: return
        if (episodeId == -1L) return
        if (duration == 0) return

        val seconds = position * 1000L
        val totalSeconds = duration * 1000L
        logEpisodeStarted(currentEp)
        // Save last second seen and mark as seen if needed
        currentEp.last_second_seen = seconds
        currentEp.total_seconds = totalSeconds

        episodePosition = seconds

        val progress = playerPreferences.progressPreference().get()
        val shouldTrack = !incognitoMode || hasTrackers
        if (seconds >= totalSeconds * progress && shouldTrack && episodeCompletion.complete(currentEp.id)) {
            if (!isNetworkStreamSession && !currentEp.seen) {
                currentEp.toDomainEpisode()?.let(discordActivityLog::onEpisodeSeen)
            }
            // Mark it seen now: saveWatchingProgress() below persists the flag from its own
            // coroutine, which can run before updateEpisodeProgressOnComplete() sets it
            if (!isNetworkStreamSession) currentEp.seen = true
            viewModelScope.launchNonCancellable {
                updateEpisodeProgressOnComplete(currentEp)
            }
        }

        saveWatchingProgress(currentEp)

        val inDownloadRange = seconds.toDouble() / totalSeconds > 0.35
        if (inDownloadRange) {
            downloadNextEpisodes()
        }
        if (seconds.toDouble() / totalSeconds > PRELOAD_NEXT_EPISODE_PROGRESS) {
            preloadNextEpisode()
        }
    }

    private var startedEpisodeId = -1L

    private fun logEpisodeStarted(episode: Episode) {
        val id = episode.id ?: return
        if (isNetworkStreamSession || id == startedEpisodeId) return
        startedEpisodeId = id
        if (!episode.seen && episode.last_second_seen == 0L) {
            episode.toDomainEpisode()?.let(discordActivityLog::onEpisodeStarted)
        }
    }

    private var preloadedEpisodeId = -1L

    private fun preloadNextEpisode() {
        if (!playerPreferences.preloadNextEpisode().get()) return
        val nextId = getAdjacentEpisodeId(previous = false).takeIf { it != -1L } ?: return
        if (nextId == preloadedEpisodeId) return
        preloadedEpisodeId = nextId

        val nextEpisode = currentPlaylist.value.firstOrNull { it.id == nextId }?.toDomainEpisode() ?: return
        val anime = currentAnime.value ?: return
        // The anime's own source, also when this episode plays from a fallback source
        val source = sourceManager.getOrStub(anime.source)
        viewModelScope.launchIO {
            try {
                NextEpisodePreloader.preload(context, nextEpisode, anime, source)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Couldn't preload the next episode" }
            }
        }
    }

    private suspend fun updateEpisodeProgressOnComplete(currentEp: Episode) {
        if (isNetworkStreamSession) return
        currentEp.seen = true
        updateTrackEpisodeSeen(currentEp)
        deleteEpisodeIfNeeded(currentEp)

        val markDuplicateAsSeen = libraryPreferences.markDuplicateSeenEpisodeAsSeen.get()
            .contains(LibraryPreferences.MARK_DUPLICATE_EPISODE_SEEN_EXISTING)
        if (!markDuplicateAsSeen) return

        val duplicateUnseenEpisodes = currentPlaylist.value
            .mapNotNull { episode ->
                if (
                    !episode.seen &&
                    episode.isRecognizedNumber &&
                    episode.episode_number == currentEp.episode_number
                ) {
                    EpisodeUpdate(id = episode.id!!, seen = true)
                } else {
                    null
                }
            }
        updateEpisode.awaitAll(duplicateUnseenEpisodes)
    }

    private fun downloadNextEpisodes() {
        if (isNetworkStreamSession || downloadAheadAmount == 0) return
        val anime = currentAnime.value ?: return

        // Only download ahead if current + next episode is already downloaded too to avoid jank
        if (getCurrentEpisodeIndex() == currentPlaylist.value.lastIndex) return
        val currentEpisode = currentEpisode.value ?: return

        val nextEpisode = currentPlaylist.value[getCurrentEpisodeIndex() + 1]
        val episodesAreDownloaded =
            EpisodeLoader.isDownload(context, currentEpisode.toDomainEpisode()!!, anime) &&
                EpisodeLoader.isDownload(context, nextEpisode.toDomainEpisode()!!, anime)

        viewModelScope.launchIO {
            if (!episodesAreDownloaded) {
                return@launchIO
            }
            val episodesToDownload = getNextEpisodes.await(anime.id, nextEpisode.id!!)
                .take(downloadAheadAmount)
            downloadManager.downloadEpisodesByPriority(anime, episodesToDownload, autoStart = true, automatic = false)
        }
    }

    /**
     * Determines if deleting option is enabled and nth to last episode actually exists.
     * If both conditions are satisfied enqueues episode for delete
     * @param chosenEpisode current episode, which is going to be marked as seen.
     */
    private fun deleteEpisodeIfNeeded(chosenEpisode: Episode) {
        if (isNetworkStreamSession) return
        // Determine which episode should be deleted and enqueue
        val currentEpisodePosition = currentPlaylist.value.indexOf(chosenEpisode)
        val removeAfterSeenSlots = downloadPreferences.removeAfterReadSlots.get()
        val episodeToDelete = currentPlaylist.value.getOrNull(
            currentEpisodePosition - removeAfterSeenSlots,
        )
        // If episode is completely seen no need to download it
        episodeToDownload = null

        // Check if deleting option is enabled and episode exists
        if (removeAfterSeenSlots != -1 && episodeToDelete != null) {
            enqueueDeleteSeenEpisodes(episodeToDelete)
        }
    }

    fun saveCurrentEpisodeWatchingProgress() {
        currentEpisode.value?.let { saveWatchingProgress(it) }
    }

    /**
     * Called when episode is changed in player or when activity is paused.
     */
    private fun saveWatchingProgress(episode: Episode) {
        viewModelScope.launchNonCancellable {
            saveEpisodeProgress(episode)
            saveEpisodeHistory(episode)
        }
    }

    /**
     * Saves this [episode] progress (last second seen and whether it's seen).
     * If incognito mode isn't on or has at least 1 tracker
     */
    private suspend fun saveEpisodeProgress(episode: Episode) {
        if (isNetworkStreamSession) return
        if (!incognitoMode || hasTrackers) {
            episodeProgressSaver.save(episode)
        }
    }

    private val episodeCompletion = EpisodeCompletionTracker()
    private val episodeProgressSaver = EpisodeProgressSaver { update ->
        EpisodeProgressWrites.shared.fromPhone { updateEpisode.await(update) }
    }

    /**
     * Saves this [episode] last seen history if incognito mode isn't on.
     */
    private suspend fun saveEpisodeHistory(episode: Episode) {
        if (isNetworkStreamSession) return
        if (!incognitoMode) {
            val episodeId = episode.id!!
            val seenAt = Date()
            upsertHistory.await(
                AnimeHistoryUpdate(episodeId, seenAt),
            )
        }
    }

    /**
     * Bookmarks the currently active episode.
     */
    fun bookmarkEpisode(episodeId: Long?, bookmarked: Boolean) {
        if (isNetworkStreamSession) return
        viewModelScope.launchNonCancellable {
            updateEpisode.await(
                EpisodeUpdate(
                    id = episodeId!!,
                    bookmark = bookmarked,
                ),
            )
        }
    }

    /**
     * Fillermarks the currently active episode.
     */
    fun fillermarkEpisode(episodeId: Long?, fillermarked: Boolean) {
        if (isNetworkStreamSession) return
        viewModelScope.launchNonCancellable {
            updateEpisode.await(
                EpisodeUpdate(
                    id = episodeId!!,
                    fillermark = fillermarked,
                ),
            )
        }
    }

    fun takeScreenshot(cachePath: String, showSubtitles: Boolean): InputStream? {
        val filename = cachePath + "/${System.currentTimeMillis()}_mpv_screenshot_tmp.png"
        val subtitleFlag = if (showSubtitles) "subtitles" else "video"

        mpv.command("screenshot-to-file", filename, subtitleFlag)
        val tempFile = File(filename).takeIf { it.exists() } ?: return null
        val newFile = File("$cachePath/mpv_screenshot.png")

        newFile.delete()
        tempFile.renameTo(newFile)
        return newFile.takeIf { it.exists() }?.inputStream()
    }

    /**
     * Saves the screenshot on the pictures directory and notifies the UI of the result.
     * There's also a notification to allow sharing the image somewhere else or deleting it.
     */
    fun saveImage(imageStream: () -> InputStream, timePos: Int?) {
        val anime = currentAnime.value ?: return

        val notifier = SaveImageNotifier(context)
        notifier.onClear()

        val seconds = timePos?.let { Utils.prettyTime(it) } ?: return
        val filename = generateFilename(anime, seconds) ?: return

        // Pictures directory.
        val relativePath = DiskUtil.buildValidFilename(anime.title)

        // Copy file in background.
        viewModelScope.launchNonCancellable {
            try {
                val uri = imageSaver.save(
                    image = Image.Page(
                        inputStream = imageStream,
                        name = filename,
                        location = Location.Pictures(relativePath),
                    ),
                )
                notifier.onComplete(uri)
                eventChannel.send(Event.SavedImage(SaveImageResult.Success(uri)))
            } catch (e: Throwable) {
                notifier.onError(e.message)
                eventChannel.send(Event.SavedImage(SaveImageResult.Error(e)))
            }
        }
    }

    /**
     * Shares the screenshot and notifies the UI with the path of the file to share.
     * The image must be first copied to the internal partition because there are many possible
     * formats it can come from, like a zipped chapter, in which case it's not possible to directly
     * get a path to the file and it has to be decompressed somewhere first. Only the last shared
     * image will be kept so it won't be taking lots of internal disk space.
     */
    fun shareImage(imageStream: () -> InputStream, timePos: Int?) {
        val anime = currentAnime.value ?: return

        val destDir = context.cacheImageDir

        val seconds = timePos?.let { Utils.prettyTime(it) } ?: return
        val filename = generateFilename(anime, seconds) ?: return

        try {
            viewModelScope.launchIO {
                destDir.deleteRecursively()
                val uri = imageSaver.save(
                    image = Image.Page(
                        inputStream = imageStream,
                        name = filename,
                        location = Location.Cache,
                    ),
                )
                eventChannel.send(Event.ShareImage(uri, seconds))
            }
        } catch (e: Throwable) {
            logcat(LogPriority.ERROR, e)
        }
    }

    /**
     * Sets the screenshot as art and notifies the UI of the result.
     */
    fun setAsArt(artType: ArtType, imageStream: () -> InputStream) {
        val anime = currentAnime.value ?: return
        val episode = currentEpisode.value ?: return

        viewModelScope.launchNonCancellable {
            val result = try {
                when (artType) {
                    ArtType.Cover -> anime.editCover(
                        localAnimeCoverManager,
                        imageStream(),
                        updateAnime,
                        coverCache,
                    )

                    ArtType.Background -> anime.editBackground(
                        localAnimeBackgroundManager,
                        imageStream(),
                        updateAnime,
                        backgroundCache,
                    )

                    ArtType.Thumbnail -> episode.editThumbnail(
                        anime,
                        localEpisodeThumbnailManager,
                        imageStream(),
                    )
                }

                SetAsArt.Success
            } catch (e: Exception) {
                SetAsArt.Error
            }
            eventChannel.send(Event.SetArtResult(result, artType))
        }
    }

    /**
     * Results of the save image feature.
     */
    sealed class SaveImageResult {
        class Success(val uri: Uri) : SaveImageResult()
        class Error(val error: Throwable) : SaveImageResult()
    }

    private fun updateTrackEpisodeSeen(episode: Episode) {
        if (basePreferences.incognitoMode.get() || !hasTrackers) return
        if (!trackPreferences.autoUpdateTrack.get()) return

        val anime = currentAnime.value ?: return

        viewModelScope.launchNonCancellable {
            trackEpisode.await(context, anime.id, episode.episode_number.toDouble())
        }
    }

    /**
     * Enqueues this [episode] to be deleted when [deletePendingEpisodes] is called. The download
     * manager handles persisting it across process deaths.
     */
    private fun enqueueDeleteSeenEpisodes(episode: Episode) {
        if (!episode.seen) return
        val anime = currentAnime.value ?: return
        viewModelScope.launchNonCancellable {
            downloadManager.enqueueEpisodesToDelete(listOf(episode.toDomainEpisode()!!), anime)
        }
    }

    /**
     * Deletes all the pending episodes. This operation will run in a background thread and errors
     * are ignored.
     */
    fun deletePendingEpisodes() {
        viewModelScope.launchNonCancellable {
            downloadManager.deletePendingEpisodes()
        }
    }

    /**
     * Returns the skipIntroLength used by this anime or the default one.
     */
    fun getAnimeSkipIntroLength(): Int {
        val default = gesturePreferences.defaultIntroLength().get()
        val anime = currentAnime.value ?: return default
        val skipIntroLength = anime.skipIntroLength
        val skipIntroDisable = anime.skipIntroDisable
        return when {
            skipIntroDisable -> 0
            skipIntroLength <= 0 -> default
            else -> anime.skipIntroLength
        }
    }

    /**
     * Updates the skipIntroLength for the open anime.
     */
    fun setAnimeSkipIntroLength(skipIntroLength: Long) {
        val anime = currentAnime.value ?: return
        if (!anime.favorite) return
        // Skip unnecessary database operation
        if (skipIntroLength == getAnimeSkipIntroLength().toLong()) return
        viewModelScope.launchIO {
            setAnimeViewerFlags.awaitSetSkipIntroLength(anime.id, skipIntroLength)
            _currentAnime.update { _ -> getAnime.await(anime.id) }
        }
    }

    /**
     * Generate a filename for the given [anime] and [timePos]
     */
    private fun generateFilename(
        anime: Anime,
        timePos: String,
    ): String? {
        val episode = currentEpisode.value ?: return null
        val filenameSuffix = " - $timePos"
        return DiskUtil.buildValidFilename(
            "${anime.title} - ${episode.name}".takeBytes(
                DiskUtil.MAX_FILE_NAME_BYTES - filenameSuffix.byteSize(),
            ),
        ) +
            filenameSuffix
    }

    /**
     * Returns the response of the AniSkipApi for this episode.
     * just works if tracking is enabled.
     */
    suspend fun aniSkipResponse(playerDuration: Int?): List<TimeStamp>? {
        val animeId = currentAnime.value?.id ?: return null
        var malId: Long?
        val episodeNumber = currentEpisode.value?.episode_number?.toInt() ?: return null
        if (getTracks.await(animeId).isEmpty()) {
            logcat { "AniSkip: No tracks found for anime $animeId" }
            return null
        }

        getTracks.await(animeId).map { track ->
            val tracker = trackerManager.get(track.trackerId)
            malId = when (tracker) {
                is MyAnimeList -> track.remoteId
                is Anilist -> AniSkipApi(json).getMalIdFromAL(track.remoteId)
                else -> null
            }
            val duration = playerDuration ?: return null
            return malId?.let {
                AniSkipApi(json).getResult(it.toInt(), episodeNumber, duration.toLong())
            }
        }
        return null
    }

    /** Whether openings or endings are handled at all; AniSkip is only queried when they are. */
    val introSkipEnabled: Boolean
        get() = playerPreferences.openingSkipMode().get() != ChapterSkipMode.Off ||
            playerPreferences.endingSkipMode().get() != ChapterSkipMode.Off

    private val chapterSkipPlanner = ChapterSkipPlanner()

    private fun plannerChapters() = chapters.value.map {
        ChapterSkipPlanner.Chapter(start = it.start, type = it.chapterType, name = it.name)
    }

    fun setChapter(position: Float) {
        getCurrentChapter(position)?.let { (_, chapter) ->
            if (currentChapter.value != chapter) {
                _currentChapter.update { _ -> chapter }
            }
        }

        // Chapters and positions can still belong to the previous video while one is loading
        if (isLoadingEpisode.value) return

        // Moving through the opening or ending isn't watching it
        if (isPreviewingVideo) return

        val action = chapterSkipPlanner.onPosition(
            episodeKey = currentEpisode.value?.id,
            position = position,
            duration = duration.value,
            chapters = plannerChapters(),
            settings = ChapterSkipPlanner.Settings(
                openingMode = playerPreferences.openingSkipMode().get(),
                endingMode = playerPreferences.endingSkipMode().get(),
                countdownSeconds = playerPreferences.waitingTimeIntroSkip().get(),
                hasNextEpisode = hasNextEpisode.value,
            ),
        )
        applyChapterSkipAction(action)
    }

    fun onSkipIntro() {
        if (isLoadingEpisode.value) return
        applyChapterSkipAction(
            chapterSkipPlanner.onButtonPressed(
                position = pos.value,
                duration = duration.value,
                chapters = plannerChapters(),
            ),
        )
    }

    private fun applyChapterSkipAction(action: ChapterSkipPlanner.Action) {
        when (action) {
            ChapterSkipPlanner.Action.None -> _skipIntroText.update { _ -> null }

            is ChapterSkipPlanner.Action.ShowSkipButton -> updateSkipIntroButton(action.chapter.type)

            is ChapterSkipPlanner.Action.CountingDown -> {
                if (action.started) {
                    val text = if (action.playNext) {
                        context.stringResource(
                            TLMR.strings.player_ending_play_next_toast,
                            action.chapter.name,
                            action.secondsLeft,
                        )
                    } else {
                        context.stringResource(
                            AYMR.strings.player_aniskip_dontskip_toast,
                            action.chapter.name,
                            action.secondsLeft,
                        )
                    }
                    eventChannel.trySend(Event.ShowToast(text))
                }
                _skipIntroText.update { _ -> context.stringResource(AYMR.strings.player_aniskip_dontskip) }
            }

            is ChapterSkipPlanner.Action.SkipTo -> {
                updateSkipIntroButton(action.chapter.type)
                seekToWithText(
                    // Seek to whole seconds, so round up to land past the chapter's start
                    seekValue = ceil(action.position).toInt(),
                    text = context.stringResource(AYMR.strings.player_aniskip_skip, action.chapter.name),
                )
            }

            is ChapterSkipPlanner.Action.EndOfEpisode -> {
                if (playerPreferences.autoplayEnabled().get() && hasNextEpisode.value) {
                    playNextEpisodeAfterEnding()
                } else {
                    updateSkipIntroButton(action.chapter.type)
                    // Let the video end; mpv keeps the last frame (keep-open)
                    seekToWithText(
                        seekValue = duration.value.toInt(),
                        text = context.stringResource(AYMR.strings.player_aniskip_skip, action.chapter.name),
                    )
                }
            }

            is ChapterSkipPlanner.Action.PlayNext -> playNextEpisodeAfterEnding()
        }
    }

    /**
     * The rest of the episode is the ending: handle it as reaching the end of the video (marks the
     * episode seen with the usual progress threshold) and start the next one, as autoplay does.
     */
    private fun playNextEpisodeAfterEnding() {
        // Don't leave "Skip Ending" up while the next episode loads
        _skipIntroText.update { _ -> null }
        val totalSeconds = duration.value.toInt()
        if (totalSeconds > 0) onSecondReached(totalSeconds, totalSeconds)
        changeEpisode(previous = false, autoPlay = true)
    }

    private fun updateSkipIntroButton(chapterType: ChapterType) {
        val skipButtonString = chapterType.getStringRes()

        _skipIntroText.update { _ ->
            skipButtonString?.let {
                context.stringResource(
                    AYMR.strings.player_skip_action,
                    context.stringResource(skipButtonString),
                )
            }
        }
    }

    private fun getCurrentChapter(position: Float? = null): IndexedValue<IndexedSegment>? {
        return chapters.value.withIndex()
            .filter { it.value.start <= (position ?: pos.value) }
            .maxByOrNull { it.value.start }
    }

    fun setPrimaryCustomButtonTitle(button: CustomButton) {
        _primaryButtonTitle.update { _ -> button.name }
    }

    sealed class Event {
        data class SetArtResult(val result: SetAsArt, val artType: ArtType) : Event()
        data class SavedImage(val result: SaveImageResult) : Event()
        data class ShareImage(val uri: Uri, val seconds: String) : Event()
        data class ShowToast(val text: String) : Event()

        /** The episode can't be played; the player shows [error] and closes. */
        data class EpisodeUnavailable(val error: Throwable) : Event()
        data class ChangeEpisode(val episodeId: Long, val autoPlay: Boolean) : Event()
        data class ChangeQueueTitle(val animeId: Long, val episodeId: Long) : Event()
        data class SetVideo(val video: Video, val position: Long? = null) : Event()

        /** Stops the video handed to mpv as [playbackId], unless another one replaced it already. */
        data class StopPlayback(val playbackId: Int) : Event()
        data class SetKeyboardVisibility(val visible: Boolean?) : Event()
    }
}

private const val PREVIEW_SEEK_END_MARGIN_SECONDS = 2

fun CustomButton.execute(mpv: MPV) {
    mpv.command("script-message", "call_button_$id")
}

fun CustomButton.executeLongPress(mpv: MPV) {
    mpv.command("script-message", "call_button_${id}_long")
}

fun Float.normalize(inMin: Float, inMax: Float, outMin: Float, outMax: Float): Float {
    return (this - inMin) * (outMax - outMin) / (inMax - inMin) + outMin
}
