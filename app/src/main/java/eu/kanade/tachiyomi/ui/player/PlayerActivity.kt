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
 * Code is a mix between PlayerActivity from mpvKt and the former
 * PlayerActivity from Aniyomi.
 */
package eu.kanade.tachiyomi.ui.player

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.graphics.Rect
import android.media.AudioManager
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Rational
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.withStarted
import androidx.media.AudioAttributesCompat
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import androidx.window.layout.WindowMetricsCalculator
import aniyomi.core.common.torrent.TorrentFileIndex
import aniyomi.core.common.torrent.TorrentPreferences
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.Inject
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SerializableHoster.Companion.serialize
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.PlayerData
import eu.kanade.tachiyomi.data.database.models.anime.toDomainEpisode
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.databinding.PlayerLayoutBinding
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.source.anime.isNsfw
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.controls.PlayerControls
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.preview.SeekFrameSource
import eu.kanade.tachiyomi.ui.player.settings.AdvancedPlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils.Companion.getStringRes
import eu.kanade.tachiyomi.ui.player.utils.DownloadSegmentStamps
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import eu.kanade.tachiyomi.ui.player.utils.VerticalVideoMemory
import eu.kanade.tachiyomi.ui.player.utils.isNearSquare
import eu.kanade.tachiyomi.ui.player.utils.isVerticalVideo
import eu.kanade.tachiyomi.ui.player.utils.resumePositionMs
import eu.kanade.tachiyomi.ui.player.utils.shouldStartInPortrait
import eu.kanade.tachiyomi.ui.player.utils.toRequestedOrientation
import eu.kanade.tachiyomi.ui.watchparty.player.PlayerWatchParty
import eu.kanade.tachiyomi.util.system.isInSamsungDex
import eu.kanade.tachiyomi.util.system.powerManager
import eu.kanade.tachiyomi.util.system.toShareIntent
import eu.kanade.tachiyomi.util.system.toast
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.launchUI
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class PlayerActivity : BaseActivity() {
    private val graph: AppGraph by lazy { metroGraph() }
    private val viewModel by viewModels<PlayerViewModel> { graph.viewModelFactory }
    private val binding by lazy { PlayerLayoutBinding.inflate(layoutInflater) }
    private val playerObserver by lazy { PlayerObserver(this, viewModel) }
    val player by lazy { binding.player }

    private val windowLayoutObserver by lazy { PlayerWindowLayoutObserver(this, binding.root, binding.player) }

    /** Set once the user picks a rotation in the player; it then applies even on near-square screens. */
    private var orientationChosenInPlayer = false

    /** False while the orientation is only a guess from earlier videos, until the real size arrives. */
    private var orientationFollowsVideoSize = false

    private val mpv by lazy { viewModel.mpv }
    private var stopCommand: Job? = null
    val windowInsetsController by lazy { WindowCompat.getInsetsController(window, window.decorView) }
    val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private var mediaSession: MediaSession? = null
    private val gesturePreferences: GesturePreferences by lazy { viewModel.gesturePreferences }
    private val playerPreferences: PlayerPreferences by lazy { viewModel.playerPreferences }

    @Inject private lateinit var audioPreferences: AudioPreferences

    @Inject private lateinit var advancedPlayerPreferences: AdvancedPlayerPreferences

    @Inject private lateinit var downloadSegmentStamps: DownloadSegmentStamps

    @Inject private lateinit var networkPreferences: NetworkPreferences

    @Inject private lateinit var subtitlePreferences: SubtitlePreferences

    @Inject private lateinit var preferenceStore: PreferenceStore
    private val castManagerState by lazy { mutableStateOf(CastManager(this, preferenceStore)) }
    val castManager: CastManager get() = castManagerState.value

    @Inject private lateinit var storageManager: StorageManager

    @Inject private lateinit var torrentServerApi: TorrentServerApi

    @Inject private lateinit var torrentServerUtils: TorrentServerUtils

    @Inject private lateinit var torrentPreferences: TorrentPreferences

    private var audioFocusRequest: AudioFocusRequestCompat? = null
    private var restoreAudioFocus: () -> Unit = {}

    private var pipRect: Rect? = null
    val isPipSupportedAndEnabled by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            playerPreferences.enablePip().get()
    }

    private var pipReceiver: BroadcastReceiver? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        var initialized = false
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                viewModel.pause()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    companion object {
        private const val WINDOW_CHANGE_MILLIS = 1_500L

        fun newIntent(
            context: Context,
            animeId: Long?,
            episodeId: Long?,
            hostList: List<Hoster>? = null,
            hostIndex: Int? = null,
            vidIndex: Int? = null,
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra("animeId", animeId)
                putExtra("episodeId", episodeId)
                hostIndex?.let { putExtra("hostIndex", it) }
                vidIndex?.let { putExtra("vidIndex", it) }
                hostList?.let { putExtra("hostList", it.serialize()) }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }

        fun newStreamIntent(
            context: Context,
            request: NetworkStreamRequest,
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(NetworkStreamRequest.EXTRA_KEY, Json.encodeToString(request))
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }

        /** Plays [queue], pairs of anime and episode ids, one after another. */
        internal fun newQueueIntent(context: Context, queue: List<Pair<Long, Long>>): Intent {
            val (animeId, episodeId) = queue.first()
            return newIntent(context, animeId, episodeId)
                .putExtra(PLAYBACK_QUEUE, queue.flatMap { (title, item) -> listOf(title, item) }.toLongArray())
        }

        /** Like [newQueueIntent], but never loads an episode from its source. */
        internal fun newDownloadQueueIntent(context: Context, queue: List<Pair<Long, Long>>): Intent =
            newQueueIntent(context, queue).putExtra(QUEUE_DOWNLOADS_ONLY, true)

        private const val PLAYBACK_QUEUE = "playback_queue"
        private const val QUEUE_DOWNLOADS_ONLY = "queue_downloads_only"
        internal const val MPV_DIR = "mpv"
        private const val MPV_FONTS_DIR = "fonts"
    }

    // AM (CONNECTIONS) -->
    @Inject private lateinit var connectionsPreferences: ConnectionsPreferences
    // <-- AM (CONNECTIONS)

    @SuppressLint("MissingSuperCall")
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val networkStreamPayload = intent.getStringExtra(NetworkStreamRequest.EXTRA_KEY)
        if (networkStreamPayload != null) {
            val request = runCatching {
                Json.decodeFromString<NetworkStreamRequest>(networkStreamPayload)
            }.getOrElse { error ->
                logcat(LogPriority.ERROR, error) { "Failed to parse network stream payload" }
                toast(MR.strings.internal_error)
                null
            }

            intent.removeExtra(NetworkStreamRequest.EXTRA_KEY)
            setIntent(intent)

            if (request != null) {
                if (appGraph.watchPartyManager.mayOpen(request)) {
                    handleNetworkStreamIntent(request)
                } else {
                    refuseToOpen()
                }
            }
            return
        }

        val animeId = intent.extras?.getLong("animeId") ?: -1
        val episodeId = intent.extras?.getLong("episodeId") ?: -1
        val hostList = intent.extras?.getString("hostList") ?: ""
        val hostIndex = intent.extras?.getInt("hostIndex") ?: -1
        val vidIndex = intent.extras?.getInt("vidIndex") ?: -1
        if (animeId == -1L || episodeId == -1L) {
            finish()
            return
        }
        NotificationReceiver.dismissNotification(
            this,
            animeId.hashCode(),
            Notifications.ID_NEW_EPISODES,
        )
        val asksForMore = hostList.isNotEmpty() || intent.hasExtra(PLAYBACK_QUEUE)
        if (!asksForMore && appGraph.watchPartyManager.isOpenInPlayer(episodeId)) return
        setIntent(intent)

        lifecycleScope.launch {
            if (appGraph.watchPartyManager.mayOpen(animeId, episodeId)) {
                openEpisode(intent, animeId, episodeId, hostList, hostIndex, vidIndex)
                return@launch
            }
            refuseToOpen()
        }
    }

    /** The host of the watch party keeps everyone on what the room watches. */
    private fun refuseToOpen() {
        toast(TLMR.strings.watch_party_only_host_chooses)
        if (viewModel.currentEpisode.value == null) finish()
    }

    private fun openEpisode(
        intent: Intent,
        animeId: Long,
        episodeId: Long,
        hostList: String,
        hostIndex: Int,
        vidIndex: Int,
    ) {
        viewModel.saveCurrentEpisodeWatchingProgress()
        if (viewModel.currentEpisode.value != null) clearCurrentVideo()

        lifecycleScope.launchNonCancellable {
            viewModel.updateIsLoadingEpisode(true)
            viewModel.updateIsLoadingHosters(true)

            val queue = intent.getLongArrayExtra(PLAYBACK_QUEUE)
                ?.asList()?.chunked(2)?.mapNotNull { pair -> if (pair.size == 2) pair[0] to pair[1] else null }
                .orEmpty()
            val initResult = viewModel.init(
                animeId,
                episodeId,
                hostList,
                hostIndex,
                vidIndex,
                queue,
                queueDownloadsOnly = intent.getBooleanExtra(QUEUE_DOWNLOADS_ONLY, false),
            )
            if (!initResult.second.getOrDefault(false)) {
                val exception = initResult.second.exceptionOrNull() ?: IllegalStateException(
                    "Unknown error",
                )
                withUIContext {
                    setInitialEpisodeError(exception)
                }
                // The activity is finishing and nothing was loaded to play.
                return@launchNonCancellable
            }

            val source = viewModel.currentSource.value
            if (source == null) {
                logcat(LogPriority.ERROR) { "Player initialized without a source" }
                withUIContext {
                    setInitialEpisodeError(
                        PlayerViewModel.ExceptionWithStringResource(
                            "No source loaded",
                            AYMR.strings.no_episode_loaded,
                        ),
                    )
                }
                return@launchNonCancellable
            }

            viewModel.updateIsLoadingHosters(false)

            lifecycleScope.launch {
                viewModel.loadHosters(
                    source = source,
                    hosterList = initResult.first.hosterList ?: emptyList(),
                    hosterIndex = initResult.first.videoIndex.first,
                    videoIndex = initResult.first.videoIndex.second,
                )
            }
        }
    }

    /** The next video doesn't start while the previous one is still selected. */
    private fun clearCurrentVideo() {
        viewModel.pause()
        viewModel.isLoading.update { true }
        viewModel.resetState()
        viewModel.cancelHosterVideoLinksJob()
    }

    @SuppressLint("ClickableViewAccessibility")
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        graph.inject(this)
        enableEdgeToEdge()
        registerSecureActivity(this)
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        lifecycleScope.launch {
            PlayerWatchParty(
                viewModel,
                appGraph.watchPartyManager,
                appGraph.partyEntries,
                isOnScreen = { lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) },
                isChangingWindow = { SystemClock.elapsedRealtime() - windowChangedAt < WINDOW_CHANGE_MILLIS },
            ).attach()
        }
        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_RESUME) onWindowChanging()
            },
        )
        lifecycleScope.launch {
            appGraph.watchPartyManager.episodeChanges.collectLatest { episode ->
                lifecycle.withStarted {
                    // The room may have moved on, or be over, by the time this is on screen again.
                    if (appGraph.watchPartyManager.isStillWanted(episode)) {
                        onNewIntent(newIntent(this@PlayerActivity, episode.animeId, episode.episodeId))
                    }
                }
            }
        }
        lifecycleScope.launch {
            appGraph.watchPartyManager.hostVideoChanges.collectLatest { request ->
                lifecycle.withStarted {
                    if (appGraph.watchPartyManager.isStillWanted(request)) handleNetworkStreamIntent(request)
                }
            }
        }

        // A configuration change recreates the activity but keeps the view model, and with it the mpv
        // instance and the episode it has loaded
        val isRecreated = viewModel.isMpvSetUp

        setupPlayerMPV(isRecreated)
        setupPlayerAudio()
        setupMediaSession()
        setupPlayerOrientation()
        windowLayoutObserver.start()

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runOnUiThread {
                toast(throwable.message)
            }
            logcat(LogPriority.ERROR, throwable)
            finish()
        }

        viewModel.eventFlow
            .onEach { event ->
                when (event) {
                    is PlayerViewModel.Event.SavedImage -> {
                        onSaveImageResult(event.result)
                    }

                    is PlayerViewModel.Event.ShareImage -> {
                        onShareImageResult(event.uri, event.seconds)
                    }

                    is PlayerViewModel.Event.SetArtResult -> {
                        onSetAsArtResult(event.result, event.artType)
                    }

                    is PlayerViewModel.Event.ShowToast -> {
                        showToast(event.text)
                    }

                    is PlayerViewModel.Event.ChangeEpisode -> {
                        changeEpisode(event.episodeId, event.autoPlay)
                    }

                    is PlayerViewModel.Event.ChangeQueueTitle -> {
                        if (viewModel.isLoadingEpisode.value) return@onEach
                        onNewIntent(
                            newIntent(this@PlayerActivity, event.animeId, event.episodeId)
                                .putExtra(PLAYBACK_QUEUE, intent.getLongArrayExtra(PLAYBACK_QUEUE))
                                .putExtra(QUEUE_DOWNLOADS_ONLY, intent.getBooleanExtra(QUEUE_DOWNLOADS_ONLY, false)),
                        )
                    }

                    is PlayerViewModel.Event.SetVideo -> {
                        setVideo(event.video, event.position)
                    }

                    is PlayerViewModel.Event.StopPlayback -> {
                        if (event.playbackId == viewModel.playbackId) mpv.command("stop")
                    }

                    is PlayerViewModel.Event.SetKeyboardVisibility -> {
                        when (event.visible) {
                            true -> showSoftwareKeyboard()

                            false -> hideSoftwareKeyboard()

                            null -> {
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                if (imm?.isActive == true) {
                                    hideSoftwareKeyboard()
                                } else {
                                    showSoftwareKeyboard()
                                }
                            }
                        }
                    }
                }
            }
            .launchIn(lifecycleScope)

        val showStatusBar = playerPreferences.showSystemStatusBar().get()
        viewModel.controlsShown
            .onEach { shown ->
                if (shown && showStatusBar) {
                    windowInsetsController.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
                }
            }
            .launchIn(lifecycleScope)

        viewModel.videoZoom.placement
            .onEach(player::show)
            .launchIn(lifecycleScope)
        player.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val isFirstLayout = oldRight == oldLeft
            val isResized = right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop
            // Rotating, folding or picture-in-picture: the placement was measured for the old size.
            if (isResized && !isFirstLayout) viewModel.videoZoom.reset()
        }

        viewModel.currentBrightness
            .onEach { brightness ->
                window.attributes = window.attributes.apply {
                    screenBrightness = brightness.coerceIn(0f, 1f)
                }
            }
            .launchIn(lifecycleScope)

        viewModel.orientationOverride
            .filterNotNull()
            .onEach {
                orientationChosenInPlayer = true
                setupPlayerOrientation()
            }
            .launchIn(lifecycleScope)

        playerPreferences.autoPortraitVerticalVideos().changes()
            .drop(1)
            .onEach { setupPlayerOrientation() }
            .launchIn(lifecycleScope)

        // The source is only known once the anime loads, which refines the guess made in onCreate
        viewModel.currentAnime
            .filterNotNull()
            .onEach { setupPlayerOrientation() }
            .launchIn(lifecycleScope)

        viewModel.viewModelScope.launchIO {
            // AM (DISCORD) -->
            updateDiscordRPC(exitingPlayer = false)

            // <-- AM (DISCORD)
        }
        // Cast -->
        // The settings can be opened while the player floats in picture-in-picture.
        playerPreferences.castBackend().changes()
            .distinctUntilChanged()
            .drop(1)
            .onEach {
                castManager.release()
                castManagerState.value = CastManager(this, preferenceStore)
            }
            .launchIn(lifecycleScope)

        // <-- Cast

        binding.controls.setContent {
            TachiyomiTheme {
                PlayerControls(
                    viewModel = viewModel,
                    castManager = castManager, // Pass the castManager instance
                    windowLayout = windowLayoutObserver.layout,
                    onBackPress = {
                        if (isPipSupportedAndEnabled && mpv.getPropertyBoolean("pause") == false &&
                            playerPreferences.pipOnExit().get()
                        ) {
                            enterPictureInPictureMode(createPipParams())
                        } else {
                            finish()
                        }
                    },
                    modifier = Modifier.onGloballyPositioned {
                        pipRect = run {
                            val boundsInWindow = it.boundsInWindow()
                            Rect(
                                boundsInWindow.left.toInt(),
                                boundsInWindow.top.toInt(),
                                boundsInWindow.right.toInt(),
                                boundsInWindow.bottom.toInt(),
                            )
                        }
                    },
                )
            }
        }

        if (!isRecreated) {
            val savedQueue = savedInstanceState?.getLongArray(PLAYBACK_QUEUE)
            val playbackIntent = if (savedQueue != null) {
                newIntent(this, savedInstanceState.getLong("animeId"), savedInstanceState.getLong("episodeId"))
                    .putExtra(PLAYBACK_QUEUE, savedQueue)
                    .putExtra(QUEUE_DOWNLOADS_ONLY, savedInstanceState.getBoolean(QUEUE_DOWNLOADS_ONLY))
            } else {
                intent
            }
            onNewIntent(playbackIntent)
        }
    }

    override fun onDestroy() {
        player.isExiting = true

        // The view model holds the server, so a video kept playing across recreation keeps it
        if (!isChangingConfigurations) SourceServerLeases.release(viewModel)

        audioFocusRequest?.let {
            AudioManagerCompat.abandonAudioFocusRequest(audioManager, it)
        }
        audioFocusRequest = null

        mediaSession?.let {
            it.isActive = false
            it.release()
        }

        if (noisyReceiver.initialized) {
            unregisterReceiver(noisyReceiver)
            noisyReceiver.initialized = false
        }

        mpv.removeLogObserver(playerObserver)
        mpv.removeObserver(playerObserver)
        // On a configuration change the view model, and its mpv, are kept for the recreated activity
        if (!isChangingConfigurations) {
            closeMpvOnceUnused()
        }
        castManager.cleanup()

        // AM (DISCORD) -->
        updateDiscordRPC(exitingPlayer = true)
        // <-- AM (DISCORD)
        super.onDestroy()
    }

    /**
     * Stops the video right away, but closes mpv only after the player's coroutines end. Cancelling
     * them doesn't interrupt one that is already running, like the AniSkip request of a video that
     * just loaded, and using a closed mpv exits the whole app.
     */
    private fun closeMpvOnceUnused() {
        val mpvUsers = listOfNotNull(
            stopCommand,
            lifecycleScope.coroutineContext.job,
            viewModel.viewModelScope.coroutineContext.job,
        )
        ProcessLifecycleOwner.get().lifecycleScope.launchIO {
            // Leaving picture-in-picture doesn't stop it in onPause
            runCatching { mpv.command("stop") }
            mpvUsers.joinAll()
            runCatching { mpv.close() }
        }
    }

    override fun onPause() {
        // The release of a held finger never arrives if the activity is recreated or leaves the screen.
        viewModel.endSpeedHold()

        // The cast device keeps its state when the player leaves the screen: pausing it here
        // stopped the TV every time the cast controls opened.
        viewModel.saveCurrentEpisodeWatchingProgress()

        updateDiscordRPC(exitingPlayer = false)

        if (isInPictureInPictureMode) {
            super.onPause()
            return
        }

        player.isExiting = true
        viewModel.suspendStallWatchdog()
        if (isFinishing) {
            viewModel.deletePendingEpisodes()
            stopCommand = ProcessLifecycleOwner.get().lifecycleScope.launchIO {
                runCatching { mpv.command("stop") }
            }
        } else {
            viewModel.pause()
        }

        super.onPause()
    }

    override fun onStop() {
        window.attributes.screenBrightness.let {
            if (playerPreferences.rememberPlayerBrightness().get() && it != -1f) {
                playerPreferences.playerBrightnessValue().set(it)
            }
        }

        // Turning the screen off also stops the activity, but the video goes on in the same window
        if (isInPictureInPictureMode && powerManager.isInteractive) {
            closeAfterPip()
        }

        super.onStop()
    }

    /**
     * Closing the picture-in-picture window only stops the activity. Left like that it plays on in the background,
     * and the next episode is opened in it.
     */
    private fun closeAfterPip() {
        if (isFinishing) return
        viewModel.deletePendingEpisodes()
        finish()
    }

    @SuppressLint("MissingSuperCall")
    override fun onUserLeaveHint() {
        if (isPipSupportedAndEnabled && mpv.getPropertyBoolean("pause") == false &&
            playerPreferences.pipOnExit().get()
        ) {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
        }
        super.onUserLeaveHint()
    }

    @Suppress("DEPRECATION")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isPipSupportedAndEnabled && mpv.getPropertyBoolean("pause") == false &&
            playerPreferences.pipOnExit().get()
        ) {
            if (viewModel.sheetShown.value == Sheets.None &&
                viewModel.panelShown.value == Panels.None &&
                viewModel.dialogShown.value == Dialogs.None
            ) {
                enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
            }
        } else {
            super.onBackPressed()
        }
    }

    // Hiding the bars through the insets controller alone leaves the window's title bar in DeX on Android 12.
    @Suppress("DEPRECATION")
    private fun hideDexTitleBar() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LOW_PROFILE
    }

    override fun onStart() {
        super.onStart()
        runCatching { setPictureInPictureParams(createPipParams()) }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (playerPreferences.dexFullscreen().get() && isInSamsungDex()) hideDexTitleBar()
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = if (playerPreferences.playerFullscreen().get()) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }

        if (playerPreferences.rememberPlayerBrightness().get()) {
            playerPreferences.playerBrightnessValue().get().let {
                if (it != -1f) viewModel.changeBrightnessTo(it)
            }
        }
        updateDiscordRPC(exitingPlayer = false)

        castManager.apply {
            registerSessionListener()
            if (castState.value == CastManager.CastState.CONNECTED) {
                updateCastState(CastManager.CastState.CONNECTED)
            }
        }
    }

    private fun executeMPVCommand(commands: Array<String>) {
        if (!player.isExiting) {
            mpv.command(*commands)
        }
    }

    private fun UniFile.writeText(text: String) {
        this.openOutputStream().use {
            it.write(text.toByteArray())
        }
    }

    private fun setupPlayerMPV(isRecreated: Boolean) {
        val mpvDir = UniFile.fromFile(applicationContext.filesDir)!!.createDirectory(MPV_DIR)!!

        val mpvConfFile = mpvDir.createFile("mpv.conf")!!
        advancedPlayerPreferences.mpvConf().get().let { mpvConfFile.writeText(it) }
        val mpvInputFile = mpvDir.createFile("input.conf")!!
        advancedPlayerPreferences.mpvInput().get().let { mpvInputFile.writeText(it) }

        copyAssets(mpvDir)

        val showBlackBars = if (subtitlePreferences.subtitleBlackBars().get()) "yes" else "no"
        mpv.setOptionString("sub-ass-force-margins", showBlackBars)
        mpv.setOptionString("sub-use-margins", showBlackBars)

        if (isRecreated) {
            player.attach(mpv)
        } else {
            player.init(mpv)
            viewModel.isMpvSetUp = true
        }

        mpv.addLogObserver(playerObserver)
        mpv.addObserver(playerObserver)
    }

    private fun copyAssets(mpvDir: UniFile) {
        val assetManager = assets
        val files = arrayOf("cacert.pem")
        for (filename in files) {
            var ins: InputStream? = null
            var out: OutputStream? = null
            try {
                ins = assetManager.open(filename, AssetManager.ACCESS_STREAMING)
                val outFile = mpvDir.createFile(filename)!!
                // Skip if the file already exists with the same size
                if (outFile.length() == ins.available().toLong()) {
                    continue
                }
                out = outFile.openOutputStream()
                ins.copyTo(out)
                logcat(LogPriority.WARN) { "Copied asset file: $filename" }
            } catch (e: IOException) {
                logcat(LogPriority.ERROR, e) { "Failed to copy asset file: $filename" }
            } finally {
                ins?.close()
                out?.close()
            }
        }
    }

    private fun setupPlayerAudio() {
        with(audioPreferences) {
            audioChannels().get().let { mpv.setPropertyString(it.property, it.value) }

            val request = AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN).also {
                it.setAudioAttributes(
                    AudioAttributesCompat.Builder().setUsage(AudioAttributesCompat.USAGE_MEDIA)
                        .setContentType(AudioAttributesCompat.CONTENT_TYPE_MUSIC).build(),
                )
                it.setOnAudioFocusChangeListener(audioFocusChangeListener)
            }.build()
            AudioManagerCompat.requestAudioFocus(audioManager, request).let {
                if (it == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return@let
                audioFocusRequest = request
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener {
        when (it) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                val oldRestore = restoreAudioFocus
                val wasPlayerPaused = mpv.getPropertyBoolean("pause") ?: false
                viewModel.pause()
                restoreAudioFocus = {
                    oldRestore()
                    if (!wasPlayerPaused) viewModel.unpause()
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mpv.command("multiply", "volume", "0.5")
                restoreAudioFocus = {
                    mpv.command("multiply", "volume", "2")
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                restoreAudioFocus()
                restoreAudioFocus = {}
            }

            AudioManager.AUDIOFOCUS_REQUEST_FAILED -> {
                logcat(LogPriority.DEBUG) { "didn't get audio focus" }
            }
        }
    }

    override fun onResume() {
        castManager.apply {
            reconnect()
            registerSessionListener()
        }

        updateDiscordRPC(exitingPlayer = false)

        if (!player.isExiting) {
            super.onResume()
            return
        }

        player.isExiting = false
        viewModel.resumeStallWatchdog()
        super.onResume()

        viewModel.currentVolume.update {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).also {
                if (it < viewModel.maxVolume) viewModel.changeMPVVolumeTo(100)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        // First, so the screen shape read below is the new one
        super.onConfigurationChanged(newConfig)
        // Folding, unfolding and rotating land here instead of recreating the activity. mpv follows its
        // surface size on its own (see AniyomiMPVView.surfaceChanged); only the orientation request
        // depends on the screen shape.
        if (isInPictureInPictureMode) {
            viewModel.hideControls()
        } else {
            setupPlayerOrientation()
        }
    }

    // Player messages replace each other: Android queues toasts, so a quick run of failing videos
    // would otherwise keep showing stale "failed" and "switching" messages long after the last one
    private var lastToast: Toast? = null

    fun showToast(message: String) {
        runOnUiThread {
            lastToast?.cancel()
            lastToast = toast(message)
        }
    }

    fun showSoftwareKeyboard() {
        val view = currentFocus ?: window.decorView
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(view, 0)
    }

    fun hideSoftwareKeyboard() {
        val view = currentFocus ?: window.decorView
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    // A bunch of observers

    internal fun onObserverEvent(property: String, value: Long) {
        if (player.isExiting) return
        when (property) {
            "time-pos" -> {
                // A jump mpv made by itself must not reach the chapter skipper either: in the
                // ending it would play the next episode. Neither does the paused phone while casting,
                // when the receiver's position drives the seek bar (see CastManager).
                if (viewModel.updatePlayBackPos(value.toFloat())) viewModel.setChapter(value.toFloat())
            }

            "demuxer-cache-time" -> viewModel.updateReadAhead(value = value)

            "volume" -> viewModel.setMPVVolume(value.toInt())

            // A rotation flag swaps the displayed width and height without changing the aspect property.
            "video-params/rotate" -> if (!isInPictureInPictureMode) setupPlayerOrientation()

            "volume-max" -> viewModel.volumeBoostCap = value.toInt() - 100

            // "chapter" -> viewModel.updateChapter(value)
            "duration" -> viewModel.duration.update { value.toFloat() }

            "user-data/current-anime/intro-length" -> viewModel.setAnimeSkipIntroLength(value)
        }
    }

    internal fun onObserverEvent(property: String) {
        if (player.isExiting) return
        when (property) {
            "chapter-list" -> {
                viewModel.loadChapters()
                viewModel.updateChapter(0)
            }

            "track-list" -> viewModel.loadTracks()
        }
    }

    internal fun onObserverEvent(property: String, value: Boolean) {
        if (player.isExiting) return
        when (property) {
            "pause" -> {
                // While casting the local player stays paused and the button mirrors the receiver.
                if (viewModel.isCasting.value) {
                    if (!value) mpv.setPropertyBoolean("pause", true)
                    return
                }
                // Quick changes, like a tap on the seek bar, are all done by the time the first one is told here.
                val isPaused = mpv.getPropertyBoolean("pause") ?: value
                viewModel.onPlayerPausedChanged(isPaused)
                if (isPaused) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

                runCatching {
                    setPictureInPictureParams(createPipParams())
                }
                updateDiscordRPC(exitingPlayer = false)
            }

            "paused-for-cache" -> {
                viewModel.isLoading.update { value }
            }

            "seeking" -> {
                viewModel.isLoading.update { value }
            }

            "eof-reached" -> {
                endFile(value)
            }
        }
    }

    val trackId: (String) -> Int? = {
        when (it) {
            "auto" -> null
            "no" -> -1
            else -> it.toInt()
        }
    }

    internal fun onObserverEvent(property: String, value: String) {
        if (player.isExiting) return
        when (property.substringBeforeLast("/")) {
            "aid" -> trackId(value)?.let { viewModel.updateAudio(it) }

            "sid" -> trackId(value)?.let { viewModel.updateSubtitle(it, viewModel.selectedSubtitles.value.second) }

            "secondary-sid" -> trackId(value)?.let {
                viewModel.updateSubtitle(viewModel.selectedSubtitles.value.first, it)
            }

            "hwdec", "hwdec-current" -> viewModel.getDecoder()

            "user-data/aniyomi" -> viewModel.handleLuaInvocation(property, value)
        }
    }

    @SuppressLint("NewApi")
    internal fun onObserverEvent(property: String, value: Double) {
        if (player.isExiting) return
        when (property) {
            "speed" -> viewModel.playbackSpeed.update { value.toFloat() }

            "video-params/aspect" -> {
                // The size is unknown when the file loads; this is the first moment a vertical video shows.
                if (!isInPictureInPictureMode) setupPlayerOrientation()
                if (isPipSupportedAndEnabled) {
                    runCatching {
                        setPictureInPictureParams(createPipParams())
                    }
                }
            }
        }
    }

    @Suppress("unused")
    internal fun onObserverEvent(property: String, value: MPVNode) {
        // Handle MPVNode property changes if needed
    }

    internal fun onTrackLoadedFailure(url: String) {
        logcat(LogPriority.ERROR) { "Failed to load track: $url" }
    }

    internal fun event(eventId: Int, data: MPVNode, playbackId: Int) {
        if (player.isExiting) return
        when (eventId) {
            MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> {
                viewModel.viewModelScope.launchIO { fileLoaded() }
            }

            MPV.mpvEvent.MPV_EVENT_SEEK -> viewModel.isLoading.update { true }

            MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> {
                player.isExiting = false
                viewModel.startSeekPrecision.usual?.let { mpv.setPropertyString("hr-seek", it) }
                // A seek served from the demuxer cache can finish before "seeking" is observed
                // as true, so its change never arrives and the spinner from the seek event stayed.
                viewModel.isLoading.update { false }
                // Read from mpv: the observed position can still be the previous file's
                viewModel.onPlaybackRestart(
                    playbackId,
                    mpv.getPropertyDouble("time-pos")?.toFloat() ?: 0f,
                    mpv.getPropertyDouble("duration")?.toFloat() ?: 0f,
                )
                updateDiscordRPCAfterSeek()
            }

            MPV.mpvEvent.MPV_EVENT_END_FILE -> {
                val errorNode = data.asMap()?.get("file_error") ?: return
                var errorMessage = errorNode.asString() ?: "Error: File ended"

                val httpError = playerObserver.httpError
                if (!httpError.isNullOrEmpty()) {
                    errorMessage += ": $httpError"
                    playerObserver.httpError = null
                }

                logcat(LogPriority.ERROR) { errorMessage }
                // A rate-limited host isn't the cache's fault, and asking it again keeps the limit going.
                val cacheMayBeAtFault = !HosterLoader.isRateLimited(errorMessage)
                if (playbackId == viewModel.videoCachePlaybackId && playbackId == viewModel.playbackId &&
                    cacheMayBeAtFault
                ) {
                    viewModel.videoCachePlaybackId = -1
                    retryWithoutVideoCache()
                    return
                }
                viewModel.onPlaybackError(playbackId, errorMessage)
            }
        }
    }

    // The cache is only a speedup: a broken block or a host the proxy can't handle must never stop
    // a video that plays fine on its own.
    private fun retryWithoutVideoCache() {
        val video = viewModel.currentVideo.value ?: return
        // While the episode is still opening, setVideo picks the saved resume position itself.
        val position = if (viewModel.isLoadingEpisode.value) null else (viewModel.pos.value * 1000).toLong()
        logcat(LogPriority.WARN) { "Retrying ${video.videoTitle} without the video cache" }
        runOnUiThread { setVideo(video, position, useVideoCache = false) }
    }

    fun createPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val anime = viewModel.currentAnime.value
            val episode = viewModel.currentEpisode.value

            if (anime != null && episode != null) {
                builder.setTitle(anime.title).setSubtitle(episode.name)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val autoEnter = playerPreferences.pipOnExit().get()
            builder.setAutoEnterEnabled(mpv.getPropertyBoolean("pause") == false && autoEnter)
            builder.setSeamlessResizeEnabled(mpv.getPropertyBoolean("pause") == false && autoEnter)
        }
        builder.setActions(
            createPipActions(
                context = this,
                isPaused = mpv.getPropertyBoolean("pause") ?: true,
                replaceWithPrevious = playerPreferences.pipReplaceWithPrevious().get(),
                playlistCount = viewModel.currentPlaylist.value.size,
                playlistPosition = viewModel.getCurrentEpisodeIndex(),
            ),
        )
        builder.setSourceRectHint(pipRect)
        mpv.getPropertyInt("video-params/h")?.let {
            val height = it
            val width = it * (player.getVideoOutAspect() ?: return@let)
            val rational = Rational(height, width.toInt()).toFloat()
            if (rational in 0.42..2.38) builder.setAspectRatio(Rational(width.toInt(), height))
        }
        return builder.build()
    }

    private var windowChangedAt = 0L

    /** Going to picture-in-picture and back can stop the video for a moment, which isn't a pause of the user. */
    private fun onWindowChanging() {
        windowChangedAt = SystemClock.elapsedRealtime()
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        onWindowChanging()
        if (!isInPictureInPictureMode) {
            pipReceiver?.let {
                unregisterReceiver(pipReceiver)
                pipReceiver = null
            }
            // The window was expanded if the activity is still started, and closed otherwise
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) closeAfterPip()
        } else {
            setPictureInPictureParams(createPipParams())
            viewModel.hideControls()
            viewModel.hideSeekBar()
            viewModel.isBrightnessSliderShown.update { false }
            viewModel.isVolumeSliderShown.update { false }
            viewModel.sheetShown.update { Sheets.None }
            pipReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent == null || intent.action != PIP_INTENTS_FILTER) return
                    when (intent.getIntExtra(PIP_INTENT_ACTION, 0)) {
                        PIP_PAUSE -> viewModel.pause()
                        PIP_PLAY -> viewModel.unpause()
                        PIP_NEXT -> viewModel.changeEpisode(false)
                        PIP_PREVIOUS -> viewModel.changeEpisode(true)
                        PIP_SKIP -> viewModel.seekBy(10)
                    }
                    setPictureInPictureParams(createPipParams())
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(pipReceiver, IntentFilter(PIP_INTENTS_FILTER), RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(pipReceiver, IntentFilter(PIP_INTENTS_FILTER))
            }
        }

        windowLayoutObserver.update()
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    }

    private fun setupPlayerOrientation() {
        if (player.isExiting) return
        val videoAspect = player.getVideoFrameAspect()
        // Between episodes the size is unknown again; keep what the previous video asked for instead of
        // flipping to the default orientation and back.
        if (videoAspect == null && orientationFollowsVideoSize && !orientationChosenInPlayer && dependsOnVideo()) return
        orientationFollowsVideoSize = videoAspect != null
        if (videoAspect != null && !orientationChosenInPlayer) {
            viewModel.rememberVideoShape(vertical = isVerticalVideo(videoAspect))
        }
        val autoPortrait = playerPreferences.autoPortraitVerticalVideos().get()
        val orientationType = if (
            !orientationChosenInPlayer &&
            autoPortrait &&
            (isVerticalVideo(videoAspect) || (videoAspect == null && rememberedVertical()))
        ) {
            PlayerOrientation.Video
        } else {
            viewModel.orientationOverride.value ?: playerPreferences.defaultPlayerOrientationType().get()
        }
        val orientation = orientationType.toRequestedOrientation(
            videoAspect = videoAspect,
            keepScreenOrientation = !orientationChosenInPlayer &&
                playerPreferences.keepOrientationOnNearSquareScreens().get() &&
                isNearSquareScreen(),
        )
        if (requestedOrientation != orientation) requestedOrientation = orientation
    }

    /** The shape of the last video of this anime, or of its source, while the new video's size is unknown. */
    private fun rememberedVertical(): Boolean {
        val animeId = viewModel.currentAnime.value?.id ?: intent.extras?.getLong("animeId") ?: return false
        val sourceId = viewModel.currentAnime.value?.source
        val memory = VerticalVideoMemory.shared(this)
        return shouldStartInPortrait(
            autoPortraitEnabled = playerPreferences.autoPortraitVerticalVideos().get(),
            orientationChosenInPlayer = orientationChosenInPlayer,
            animeVertical = memory.ofAnime(animeId),
            sourceVertical = sourceId?.let(memory::ofSource),
        )
    }

    private fun dependsOnVideo(): Boolean =
        playerPreferences.autoPortraitVerticalVideos().get() ||
            (viewModel.orientationOverride.value ?: playerPreferences.defaultPlayerOrientationType().get()) ==
            PlayerOrientation.Video

    /** The whole screen's shape (not this window's, which a forced orientation may letterbox). */
    private fun isNearSquareScreen(): Boolean {
        val bounds = WindowMetricsCalculator.getOrCreate().computeMaximumWindowMetrics(this).bounds
        return isNearSquare(bounds.width(), bounds.height())
    }

    /** mpv handles the play and pause keys itself, but while casting they are for the receiver. */
    private fun handledByCastDevice(keyCode: Int): Boolean {
        if (!viewModel.isCasting.value) return false
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> viewModel.pauseUnpause()
            KeyEvent.KEYCODE_MEDIA_PLAY -> if (viewModel.paused.value) viewModel.pauseUnpause()
            KeyEvent.KEYCODE_MEDIA_PAUSE -> if (!viewModel.paused.value) viewModel.pauseUnpause()
            else -> return false
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (handledByCastDevice(keyCode)) return true
        when (keyCode) {
            // While casting these step the TV's volume, so the phone's slider would be misleading.
            KeyEvent.KEYCODE_VOLUME_UP -> {
                viewModel.changeVolumeBy(1)
                if (!viewModel.isCasting.value) viewModel.displayVolumeSlider()
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                viewModel.changeVolumeBy(-1)
                if (!viewModel.isCasting.value) viewModel.displayVolumeSlider()
            }

            KeyEvent.KEYCODE_DPAD_LEFT -> viewModel.handleLeftDoubleTap()

            KeyEvent.KEYCODE_DPAD_RIGHT -> viewModel.handleRightDoubleTap()

            KeyEvent.KEYCODE_SPACE -> viewModel.pauseUnpause()

            KeyEvent.KEYCODE_MEDIA_STOP -> finishAndRemoveTask()

            KeyEvent.KEYCODE_MEDIA_REWIND -> viewModel.handleLeftDoubleTap()

            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> viewModel.handleRightDoubleTap()

            // other keys should be bound by the user in input.conf ig
            else -> {
                event?.let { player.onKey(it) }
                super.onKeyDown(keyCode, event)
            }
        }
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (player.onKey(event!!)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun setupMediaSession() {
        val previousAction = gesturePreferences.mediaPreviousGesture().get()
        val playAction = gesturePreferences.mediaPlayPauseGesture().get()
        val nextAction = gesturePreferences.mediaNextGesture().get()

        mediaSession = MediaSession(this, "PlayerActivity").apply {
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        when (playAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {}

                            SingleActionGesture.PlayPause -> {
                                super.onPlay()
                                viewModel.unpause()
                                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPlay.keyCode)
                            }

                            SingleActionGesture.Switch -> {}
                        }
                    }

                    override fun onPause() {
                        // Connecting to a cast device pauses the player, which lands here. Neither the
                        // cast session listener nor the device's playback may be touched: removing the
                        // listener lost the "connected" event, and pausing the device stopped the TV.
                        when (playAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {}

                            SingleActionGesture.PlayPause -> {
                                super.onPause()
                                viewModel.pause()
                                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPlay.keyCode)
                            }

                            SingleActionGesture.Switch -> {}
                        }
                    }

                    override fun onSkipToPrevious() {
                        when (previousAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {
                                viewModel.leftSeek()
                            }

                            SingleActionGesture.PlayPause -> {
                                viewModel.pauseUnpause()
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaPrevious.keyCode)
                            }

                            SingleActionGesture.Switch -> viewModel.changeEpisode(true)
                        }
                    }

                    override fun onSkipToNext() {
                        when (nextAction) {
                            SingleActionGesture.None -> {}

                            SingleActionGesture.Seek -> {
                                viewModel.rightSeek()
                            }

                            SingleActionGesture.PlayPause -> {
                                viewModel.pauseUnpause()
                            }

                            SingleActionGesture.Custom -> {
                                mpv.command("keypress", CustomKeyCodes.MediaNext.keyCode)
                            }

                            SingleActionGesture.Switch -> viewModel.changeEpisode(false)
                        }
                    }

                    override fun onStop() {
                        super.onStop()
                        isActive = false
                        this@PlayerActivity.onStop()
                    }
                },
            )
            setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_STOP or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackState.ACTION_SKIP_TO_NEXT,
                    )
                    .build(),
            )
            isActive = true
        }

        val filter = IntentFilter().apply { addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY) }
        registerReceiver(noisyReceiver, filter)
        noisyReceiver.initialized = true
    }

    // ==== END MPVKT ====

    override fun onSaveInstanceState(outState: Bundle) {
        if (!isChangingConfigurations) {
            viewModel.onSaveInstanceStateNonConfigurationChange()
        }
        intent.getLongArrayExtra(PLAYBACK_QUEUE)?.let { queue ->
            outState.putLongArray(PLAYBACK_QUEUE, queue)
            outState.putBoolean(QUEUE_DOWNLOADS_ONLY, intent.getBooleanExtra(QUEUE_DOWNLOADS_ONLY, false))
            outState.putLong("animeId", intent.getLongExtra("animeId", -1L))
            outState.putLong("episodeId", intent.getLongExtra("episodeId", -1L))
        }
        super.onSaveInstanceState(outState)
    }

    /**
     * Switches to the episode based on [episodeId],
     * @param episodeId id of the episode to switch the player to
     * @param autoPlay whether the episode is switching due to auto play
     */
    internal fun changeEpisode(episodeId: Long?, autoPlay: Boolean = false) {
        lifecycleScope.launch {
            val animeId = viewModel.currentAnime.value?.id
            if (animeId == null || episodeId == null || appGraph.watchPartyManager.mayOpen(animeId, episodeId)) {
                switchToEpisode(episodeId, autoPlay)
            } else if (!autoPlay) {
                toast(TLMR.strings.watch_party_only_host_chooses)
            }
        }
    }

    private fun switchToEpisode(episodeId: Long?, autoPlay: Boolean) {
        viewModel.sheetShown.update { _ -> Sheets.None }
        viewModel.panelShown.update { _ -> Panels.None }
        viewModel.pause()
        viewModel.isLoading.update { _ -> true }
        viewModel.resetState()

        lifecycleScope.launch {
            viewModel.updateIsLoadingEpisode(true)
            viewModel.updateIsLoadingHosters(true)
            viewModel.cancelHosterVideoLinksJob()

            val pipEpisodeToasts = playerPreferences.pipEpisodeToasts().get()
            val switchMethod = viewModel.loadEpisode(episodeId)

            viewModel.updateIsLoadingHosters(false)

            when (switchMethod) {
                null -> {
                    if (viewModel.currentAnime.value != null && !autoPlay) {
                        launchUI { toast(AYMR.strings.no_next_episode) }
                    }
                    viewModel.isLoading.update { _ -> false }
                }

                else -> {
                    if (switchMethod.hosterList != null) {
                        when {
                            switchMethod.hosterList.isEmpty() -> setInitialEpisodeError(
                                PlayerViewModel.ExceptionWithStringResource(
                                    "Hoster list is empty",
                                    AYMR.strings.no_hosters,
                                ),
                            )

                            else -> {
                                viewModel.loadHosters(
                                    source = switchMethod.source,
                                    hosterList = switchMethod.hosterList,
                                    hosterIndex = -1,
                                    videoIndex = -1,
                                )
                            }
                        }
                    } else {
                        logcat(LogPriority.ERROR) { "Error getting links" }
                        viewModel.updateIsLoadingEpisode(false)
                        launchUI { toast(AYMR.strings.no_hosters) }
                    }

                    viewModel.updateEpisodeNavigation()
                    if (intent.hasExtra(PLAYBACK_QUEUE) && episodeId != null) {
                        intent.putExtra("episodeId", episodeId)
                    }
                    if (isInPictureInPictureMode && pipEpisodeToasts) {
                        launchUI { toast(switchMethod.episodeTitle) }
                    }
                }
            }
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun setVideo(video: Video?, position: Long? = null, useVideoCache: Boolean = true) {
        if (player.isExiting) return
        if (video == null) return
        val playbackId = viewModel.onVideoHandedToPlayer()
        // Taking the server for the next video releases this one's, without restarting a shared one
        if (!video.usesHttpServer()) SourceServerLeases.release(viewModel)

        viewModel.setSeekFrameSource(null)
        val httpHeaders = setHttpOptions(video)
        player.resetTrackSelection()
        // mpv's initial audio pick follows the show's language; TrackSelect confirms it once tracks load
        viewModel.audioTarget?.languages?.takeIf { it.isNotEmpty() }?.let { languages ->
            mpv.setPropertyString("alang", LanguageTags.toMpvAlang(languages))
        }

        if (viewModel.isLoadingEpisode.value) {
            viewModel.currentEpisode.value?.let { episode ->
                val keepSeenPosition = playerPreferences.preserveWatchingPosition().get()
                val resumePosition = position
                    ?: episode.id?.let(appGraph.watchPartyManager::roomPositionMillis)
                    ?: episode.toDomainEpisode()?.resumePositionMs(keepSeenPosition)
                    ?: 0L
                mpv.command("set", "start", "${resumePosition / 1000F}")
                viewModel.onVideoStartSet(resumePosition / 1000F)
            }
        } else {
            (position?.div(1000F) ?: mpv.getPropertyInt("time-pos"))?.let {
                mpv.command("set", "start", "$it")
                viewModel.onVideoStartSet(it.toFloat())
            }
        }

        val startOptions = if (playerPreferences.startAtKeyframe().get()) {
            viewModel.startSeekPrecision.keyframeOptions { mpv.getPropertyString("hr-seek") }
        } else {
            emptyList()
        }
        val videoOptions = (video.mpvArgs + extensionServerOptions(video) + startOptions)
            .joinToString(",") { (option, value) -> "$option=\"$value\"" }

        if (torrentPreferences.torrServerEnable().get() &&
            (
                video.videoUrl.startsWith(torrentServerApi.hostUrl) ||
                    video.videoUrl.startsWith("magnet") ||
                    video.videoUrl.endsWith("torrent")
                )
        ) {
            lifecycleScope.launchIO {
                TorrentServerService.start(this@PlayerActivity)
                torrentLinkHandler(video.videoUrl, video.videoTitle, videoOptions)
            }
        } else {
            lifecycleScope.launchIO {
                val httpSource = viewModel.currentSource.value as? AnimeHttpSource
                var videoUrl: String = video.videoUrl
                if (video.usesHttpServer() && httpSource != null) {
                    val server = httpSource.createHttpServer()
                    val port = server?.let { SourceServerLeases.acquire(viewModel, it) }
                    if (server != null && port == null) {
                        logcat(LogPriority.ERROR) { "Failed to start http server" }
                        launchUI {
                            toast(AYMR.strings.http_server_start_failure)
                        }
                        return@launchIO
                    }

                    val newVideo = video.copyHttpServer(port ?: 0)
                    videoUrl = newVideo.videoUrl
                    viewModel.updateVideo(newVideo)
                }
                // The extension's server is cached too: its HLS is slow to produce, so cached and prefetched
                // segments are what keep it from stalling
                if (useVideoCache && videoUrl.startsWith("http")) {
                    val cacheKey = viewModel.videoCacheKey(video)
                    VideoCacheProxy.shared(applicationContext)?.proxyUrl(videoUrl, cacheKey)?.let {
                        videoUrl = it
                        viewModel.videoCachePlaybackId = viewModel.playbackId
                        cacheKey?.let(viewModel::preferEvictingOtherVideos)
                    }
                }

                // The extension's own server works out one part at a time, which previews would keep from the video
                if (!video.usesHttpServer() && viewModel.playbackId == playbackId) {
                    viewModel.setSeekFrameSource(
                        SeekFrameSource(
                            url = video.videoUrl,
                            cacheKey = viewModel.videoCacheKey(video),
                            useVideoCache = videoUrl != video.videoUrl,
                            httpHeaders = httpHeaders,
                            mpvOptions = video.mpvArgs,
                        ),
                    )
                }

                mpv.command(
                    "loadfile",
                    parseVideoUrl(videoUrl) ?: return@launchIO,
                    "replace",
                    "0",
                    videoOptions,
                )
                // Not for torrents above: they can buffer for longer than the stall timeout
                viewModel.startStallWatchdog(playbackId)
            }
        }
        updateDiscordRPC(exitingPlayer = false)
    }

    // An extension's own server fetches (and often decrypts) every part before answering, so its
    // first bytes can take longer than the player's usual 10 seconds.
    private fun extensionServerOptions(video: Video): List<Pair<String, String>> =
        if (video.usesHttpServer()) listOf("network-timeout" to "30") else emptyList()

    /**
     * Called from the presenter if the initial load couldn't load the videos of the episode. In
     * this case the activity is closed and a toast is shown to the user.
     */
    private fun setInitialEpisodeError(error: Throwable) {
        if (error is PlayerViewModel.ExceptionWithStringResource) {
            toast(error.stringResource)
        } else {
            toast(error.message)
        }
        logcat(LogPriority.ERROR, error)
        finish()
    }

    private fun handleNetworkStreamIntent(request: NetworkStreamRequest) {
        viewModel.saveCurrentEpisodeWatchingProgress()
        lifecycleScope.launchNonCancellable {
            viewModel.prepareNetworkStream(request)
        }
    }

    private suspend fun torrentLinkHandler(videoUrl: String, title: String, videoOptions: String) {
        var index = 0

        // Wait for torrent server to be ready
        if (!TorrentServerService.wait(this@PlayerActivity, 20)) {
            withUIContext<Unit> { toast(MR.strings.unknown_error) }
            return
        }

        if (torrentServerApi.getPort() == 0) {
            val preferredPort = torrentPreferences.torrServerPort().get().toIntOrNull() ?: 8090
            torrentServerApi.setPort(preferredPort)
        }
        // check if link is from localSource
        if (videoUrl.startsWith("content://")) {
            val videoInputStream = applicationContext.contentResolver.openInputStream(videoUrl.toUri())
            val torrent = torrentServerApi.uploadTorrent(videoInputStream!!, title, false)
            val torrentUrl = torrentServerUtils.getTorrentPlayLink(torrent, 0)

            mpv.command(
                "loadfile",
                torrentUrl,
                "replace",
                "0",
                videoOptions,
            )
            return
        }

        // check if link is from magnet, in that check if index is present
        if (videoUrl.startsWith("magnet")) {
            if (videoUrl.contains("index=")) {
                index = try {
                    videoUrl.substringAfter("index=").substringBefore("&").toInt()
                } catch (_: NumberFormatException) {
                    0
                }
            }
        }

        val currentTorrent = torrentServerApi.addTorrent(videoUrl, title, "", "", false)
        val videoTorrentUrl = torrentServerUtils.getTorrentPlayLink(
            currentTorrent,
            TorrentFileIndex.OriginalOrder(index),
            title,
        )

        mpv.command(
            "loadfile",
            videoTorrentUrl,
            "replace",
            "0",
            videoOptions,
        )
    }

    fun parseVideoUrl(videoUrl: String?): String? {
        return videoUrl?.toUri()?.resolveUri(this)
            ?: videoUrl
    }

    /** Sets the headers [video] is requested with, and returns them as mpv's `http-header-fields`. */
    private fun setHttpOptions(video: Video): String {
        val resolvedHeaders = video.headers
            ?: if (viewModel.isEpisodeOnline() == true) {
                viewModel.currentSource.value as? AnimeHttpSource
            } else {
                null
            }?.headers
            ?: return ""

        val headers = resolvedHeaders
            .toMultimap()
            .mapValues { it.value.firstOrNull() ?: "" }
            .toMutableMap()

        val httpHeaderString = headers.entries.joinToString(",") { entry ->
            entry.key + ": " + entry.value.replace(",", "\\,")
        }

        mpv.setOptionString("http-header-fields", httpHeaderString)

        // need to fix the cache
        // mpv.setOptionString("cache-on-disk", "yes")
        // val cacheDir = File(applicationContext.filesDir, "media").path
        // mpv.setOptionString("cache-dir", cacheDir)
        return httpHeaderString
    }

    /**
     * Called from the presenter when a screenshot is ready to be shared. It shows Android's
     * default sharing tool.
     */
    private fun onShareImageResult(uri: Uri, seconds: String) {
        val anime = viewModel.currentAnime.value ?: return
        val episode = viewModel.currentEpisode.value ?: return

        val intent = uri.toShareIntent(
            context = applicationContext,
            message = stringResource(AYMR.strings.share_screenshot_info, anime.title, episode.name, seconds),
        )
        startActivity(Intent.createChooser(intent, stringResource(MR.strings.action_share)))
    }

    /**
     * Called from the presenter when a screenshot is saved or fails. It shows a message
     * or logs the event depending on the [result].
     */
    private fun onSaveImageResult(result: PlayerViewModel.SaveImageResult) {
        when (result) {
            is PlayerViewModel.SaveImageResult.Success -> {
                toast(MR.strings.picture_saved)
            }

            is PlayerViewModel.SaveImageResult.Error -> {
                logcat(LogPriority.ERROR, result.error)
            }
        }
    }

    /**
     * Called from the presenter when a screenshot is set as art or fails.
     * It shows a different message depending on the [result].
     */
    private fun onSetAsArtResult(result: SetAsArt, artType: ArtType) {
        toast(
            when (result) {
                SetAsArt.Success ->
                    when (artType) {
                        ArtType.Cover -> MR.strings.cover_updated
                        ArtType.Background -> AYMR.strings.background_updated
                        ArtType.Thumbnail -> AYMR.strings.thumbnail_updated
                    }

                SetAsArt.Error -> MR.strings.notification_cover_update_failed
            },
        )
    }

    // TODO: exception java.util.ConcurrentModificationException:
    //  UPDATE: MAY HAVE BEEN FIXED
    // at java.lang.Object java.util.ArrayList$Itr.next() (ArrayList.java:860)
    // at void eu.kanade.tachiyomi.ui.player.PlayerActivity.fileLoaded() (PlayerActivity.kt:1874)
    // at void eu.kanade.tachiyomi.ui.player.PlayerActivity.event(int) (PlayerActivity.kt:1566)
    // at void is.xyz.mpv.MPV.event(int, MPVNode) (MPV.java)
    private suspend fun fileLoaded() {
        if (player.isExiting) return
        viewModel.onFileLoaded()
        setMpvOptions()
        setMpvMediaTitle()
        setupChapters()
        // A downloaded file has none of the source's timestamps; use the ones saved at download
        setupDownloadSegments(EpisodeSegment.Source.Source)
        setupTracks()

        // A new episode while casting goes to the receiver; the local player stays paused. Reopening
        // the player on the episode the receiver already plays leaves it be.
        if (viewModel.isCasting.value) {
            runOnUiThread {
                mpv.setPropertyBoolean("pause", true)
                if (!castManager.isCastingEpisode(viewModel.currentEpisode.value?.id)) {
                    castManager.loadRemoteMedia(openControls = false)
                }
            }
        }

        // aniSkip stuff
        if (
            viewModel.introSkipEnabled &&
            playerPreferences.aniSkipEnabled().get() &&
            !(playerPreferences.disableAniSkipOnChapters().get() && viewModel.chapters.value.isNotEmpty())
        ) {
            viewModel.aniSkipResponse(mpv.getPropertyInt("duration"))?.let {
                viewModel.updateChapters(
                    ChapterUtils.mergeChapters(
                        currentChapters = viewModel.chapters.value,
                        stamps = it,
                        duration = mpv.getPropertyInt("duration"),
                    ),
                )
                viewModel.setChapter(viewModel.pos.value)
            }
        }
        setupDownloadSegments(EpisodeSegment.Source.Detected)
    }

    /**
     * Adds the openings/endings stored for a downloaded file (saved from the source at download
     * time, or found by opening/ending detection) that the video has none of yet.
     */
    private suspend fun setupDownloadSegments(source: EpisodeSegment.Source) {
        if (player.isExiting) return
        val video = viewModel.currentVideo.value ?: return
        val episodeId = viewModel.currentEpisode.value?.id ?: return
        val existingTypes = video.timestamps.map { it.type }.toSet() + viewModel.chapters.value.map { it.chapterType }
        val stamps = downloadSegmentStamps.forVideo(episodeId, video, existingTypes, source)
            .map { it.copy(name = it.type.getStringRes()?.let(::stringResource) ?: "") }
            .takeIf { it.isNotEmpty() }
            ?: return
        // The player may have closed or moved on to another video while the segments were read
        if (
            player.isExiting ||
            viewModel.currentEpisode.value?.id != episodeId ||
            viewModel.currentVideo.value != video
        ) {
            return
        }
        viewModel.updateChapters(
            ChapterUtils.mergeChapters(
                currentChapters = viewModel.chapters.value,
                stamps = stamps,
                duration = mpv.getPropertyInt("duration"),
            ),
        )
        viewModel.setChapter(viewModel.pos.value)
    }

    private fun setMpvOptions() {
        if (player.isExiting) return
        val video = viewModel.currentVideo.value ?: return

        // Only check for `MPV_ARGS_TAG` on downloaded videos
        if (listOf("file", "content", "data").none { video.videoUrl.startsWith(it) }) {
            return
        }

        try {
            val metadata = Json.decodeFromString<Map<String, String>>(
                mpv.getPropertyString("metadata") ?: return,
            )

            val opts = metadata[Video.MPV_ARGS_TAG]
                ?.split(";")
                ?.map { it.split("=", limit = 2) }
                ?: return

            opts.forEach { (option, value) ->
                mpv.setPropertyString(option, value)
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to read video metadata" }
        }
    }

    private suspend fun setupTracks() {
        if (player.isExiting) return
        viewModel.isLoadingTracks.update { _ -> true }

        val audioTracks = viewModel.currentVideo.value?.audioTracks?.takeIf { it.isNotEmpty() }
        val subtitleTracks = viewModel.currentVideo.value?.subtitleTracks?.takeIf { it.isNotEmpty() }

        val playbackId = viewModel.playbackId
        val onlineSubtitle = viewModel.findStoredOnlineSubtitle()
        // The player can be closed, or play another video, while the storage is read
        if (player.isExiting || viewModel.playbackId != playbackId) return

        // If no external audio or subtitle tracks are present, loadTracks() won't be
        // called and we need to call onFinishLoadingTracks() manually
        if (audioTracks == null && subtitleTracks == null) {
            onlineSubtitle?.let(viewModel::addStoredOnlineSubtitle)
            viewModel.onFinishLoadingTracks()
            return
        }

        // The video waits paused while these are downloaded, one after another, and that time isn't a stall. A
        // source can offer dozens of subtitles, so with a fast start it only waits for the ones it starts with.
        val startSubtitles = if (playerPreferences.fastVideoStart().get()) {
            listOfNotNull(subtitleTracks?.let(viewModel::externalSubtitleToStartWith))
        } else {
            subtitleTracks.orEmpty()
        }
        viewModel.suspendStallWatchdog()
        try {
            audioTracks?.forEach { audio ->
                executeMPVCommand(arrayOf("audio-add", proxiedTrackUrl(audio.url), "auto", audio.lang))
            }
            startSubtitles.forEach(::addSubtitleTrack)
            onlineSubtitle?.let(viewModel::addStoredOnlineSubtitle)
        } finally {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) viewModel.resumeStallWatchdog()
        }

        viewModel.isLoadingTracks.update { _ -> false }
        // Nothing may have been added, so no change in mpv's track list would finish loading them
        viewModel.loadTracks()

        val remainingSubtitles = subtitleTracks.orEmpty().filter { track -> startSubtitles.none { it === track } }
        if (remainingSubtitles.isNotEmpty()) loadRemainingSubtitles(remainingSubtitles, playbackId)
    }

    private fun addSubtitleTrack(subtitle: Track) {
        executeMPVCommand(arrayOf("sub-add", subtitle.url, "auto", subtitle.lang))
    }

    private fun loadRemainingSubtitles(subtitles: List<Track>, playbackId: Int) {
        viewModel.viewModelScope.launchIO {
            viewModel.isLoadingEpisode.first { !it }
            if (player.isExiting) return@launchIO
            val selectedAtStart = mpv.getPropertyInt("sid")
            for (subtitle in subtitles) {
                if (player.isExiting || viewModel.playbackId != playbackId) return@launchIO
                addSubtitleTrack(subtitle)
            }
            if (player.isExiting || viewModel.playbackId != playbackId) return@launchIO
            viewModel.onRemainingSubtitlesLoaded(selectedAtStart)
        }
    }

    // An HLS audio track needs the same playlist fixes as the video (disguised segment names), so it
    // goes through the proxy whenever the video did.
    private fun proxiedTrackUrl(url: String): String {
        if (viewModel.videoCachePlaybackId != viewModel.playbackId || !url.startsWith("http")) return url
        return VideoCacheProxy.shared(applicationContext)?.proxyUrl(url) ?: url
    }

    private fun setupChapters() {
        if (player.isExiting) return

        val timestamps = viewModel.currentVideo.value?.timestamps?.takeIf { it.isNotEmpty() }
            ?.map { timestamp ->
                if (timestamp.name.isEmpty() && timestamp.type != ChapterType.Other) {
                    timestamp.copy(
                        name = timestamp.type.getStringRes()?.let(::stringResource) ?: "",
                    )
                } else {
                    timestamp
                }
            }
            ?: return

        viewModel.updateChapters(
            ChapterUtils.mergeChapters(
                currentChapters = viewModel.chapters.value,
                stamps = timestamps,
                duration = mpv.getPropertyInt("duration"),
            ),
        )
        viewModel.setChapter(viewModel.pos.value)
    }

    private fun setMpvMediaTitle() {
        if (player.isExiting) return
        val anime = viewModel.currentAnime.value ?: return
        val episode = viewModel.currentEpisode.value ?: return

        // Write to mpv table
        mpv.setPropertyString("user-data/current-anime/episode-title", episode.name)

        val epNumber = episode.episode_number.let { number ->
            if (ceil(number) == floor(number)) number.toInt() else number
        }.toString().padStart(2, '0')

        val title = stringResource(
            AYMR.strings.mpv_media_title,
            anime.title,
            epNumber,
            episode.name,
        )

        mpv.setPropertyString("force-media-title", title)
    }

    private fun endFile(eofReached: Boolean) {
        if (eofReached && viewModel.onEndOfFile(viewModel.playbackId)) return
        if (eofReached && playerPreferences.autoplayEnabled().get()) {
            viewModel.changeEpisode(previous = false, autoPlay = true)
        }
    }

    // AM (DISCORD) -->
    private var hidePausedActivityJob: Job? = null

    /** The video is also paused in the player while it plays on a cast device, that doesn't count. */
    private fun isPausedHere() = viewModel.paused.value && !viewModel.isCasting.value

    private fun hideActivityIfStillPaused(): Job? {
        val minutes = connectionsPreferences.discordHidePausedAfter().get()
        if (minutes == 0 || !isPausedHere()) return null
        return viewModel.viewModelScope.launchIO {
            delay(minutes.minutes)
            DiscordRPCService.hideWhilePaused(applicationContext)
        }
    }

    private var seekActivityJob: Job? = null

    /** Discord counts the time by itself, so it needs the new position. Seeks in a row are sent as one. */
    private fun updateDiscordRPCAfterSeek() {
        seekActivityJob?.cancel()
        seekActivityJob = viewModel.viewModelScope.launchIO {
            delay(1.seconds)
            updateDiscordRPC(exitingPlayer = false)
        }
    }

    private fun updateDiscordRPC(exitingPlayer: Boolean) {
        if (!connectionsPreferences.enableDiscordRPC().get()) return
        seekActivityJob?.cancel()
        hidePausedActivityJob?.cancel()
        if (!exitingPlayer) hidePausedActivityJob = hideActivityIfStillPaused()

        // The view model's scope is cancelled while the player closes, before the activity could be hidden
        val scope = if (exitingPlayer) appGraph.coroutineScope else viewModel.viewModelScope
        scope.launchIO {
            try {
                if (!exitingPlayer) {
                    val timePos = mpv.getPropertyInt("time-pos") ?: return@launchIO
                    val duration = mpv.getPropertyInt("duration") ?: 1440

                    val currentPosition = timePos.toLong() * 1000
                    val startTimestamp = Calendar.getInstance().apply {
                        timeInMillis = System.currentTimeMillis() - currentPosition
                    }
                    val endTimestamp = Calendar.getInstance().apply {
                        timeInMillis = startTimestamp.timeInMillis
                        add(Calendar.SECOND, duration)
                    }

                    val anime = viewModel.currentAnime.value ?: return@launchIO
                    val episode = viewModel.currentEpisode.value ?: return@launchIO

                    DiscordRPCService.setPlayerActivity(
                        context = this@PlayerActivity,
                        PlayerData(
                            incognitoMode =
                            viewModel.currentSource.value?.isNsfw(
                                this@PlayerActivity.appGraph.animeExtensionManager,
                            ) ==
                                true ||
                                viewModel.incognitoMode,
                            animeId = anime.id,
                            animeTitle = anime.ogTitle,
                            thumbnailUrl = anime.thumbnailUrl ?: "",
                            episodeNumber = if (connectionsPreferences.useChapterTitles().get()) {
                                episode.name
                            } else {
                                episode.episode_number.toString()
                            },
                            episodeProgress = Pair(
                                viewModel.getCurrentEpisodeIndex() + 1,
                                viewModel.currentPlaylist.value.size,
                            ),
                            startTimestamp = startTimestamp.timeInMillis,
                            endTimestamp = endTimestamp.timeInMillis,
                            pausedAt = Utils.prettyTime(timePos).takeIf { isPausedHere() },
                        ),
                    )
                } else {
                    val lastUsedScreen = DiscordRPCService.lastUsedScreen
                    DiscordRPCService.setAnimeScreen(applicationContext, lastUsedScreen)
                }
            } catch (e: Exception) {
                logcat(LogPriority.ERROR) { "Error updating Discord RPC: ${e.message}" }
            }
        }
    }
}
