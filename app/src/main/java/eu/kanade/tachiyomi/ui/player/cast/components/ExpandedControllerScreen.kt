package eu.kanade.tachiyomi.ui.player.cast.components

import android.annotation.SuppressLint
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastQueueTracker
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastReconnection
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastStoppedQueue
import eu.kanade.tachiyomi.ui.player.cast.canPickCastDevice
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.closeLostGoogleCast
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastQueueSheet
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastVolumeSheet
import eu.kanade.tachiyomi.ui.player.cast.components.google.rememberGoogleCastQueue
import eu.kanade.tachiyomi.ui.player.cast.components.volume.volumeIcon
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastStatusPill
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CloseLostCastButton
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.LostDeviceCard
import eu.kanade.tachiyomi.ui.player.cast.seekBy
import eu.kanade.tachiyomi.ui.player.cast.shownSpeed
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import logcat.LogPriority
import logcat.logcat
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.abs

@SuppressLint("DefaultLocale")
@Composable
fun ExpandedControllerScreen(
    castManager: CastManager,
    castContext: CastContext,
    onBackPressed: () -> Unit,
    navigationIcon: @Composable () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var client by remember { mutableStateOf<RemoteMediaClient?>(null) }
    var mediaStatus by remember { mutableStateOf<MediaStatus?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var thumbnail by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showDeviceSheet by remember { mutableStateOf(false) }
    var showSubtitleSettings by remember { mutableStateOf(false) }
    var subtitleSettings by remember { mutableStateOf(SubtitleSettings()) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    val castSpeed = remember { CastPlaybackSpeed(context.appGraph.playerPreferences) }
    var currentSpeed by remember { mutableFloatStateOf(castSpeed.current) }
    var showQueueDialog by remember { mutableStateOf(false) }
    val castQueue = rememberGoogleCastQueue(client, castManager)
    // What Stop ended, so Play can load it again where it was: a stopped receiver has nothing to resume.
    val stoppedMedia by GoogleCastStoppedQueue.stopped.collectAsState()
    val lostDevice by GoogleCastStoppedQueue.lostDevice.collectAsState()
    val reconnecting by GoogleCastReconnection.isRunning.collectAsState()
    var lastPlaying by remember { mutableStateOf<GoogleCastStoppedQueue.Stopped?>(null) }

    fun showMetadataOf(media: MediaInfo?) {
        val metadata = media?.metadata ?: return
        thumbnail = metadata.images?.firstOrNull()?.url?.toString()
        title = metadata.getString(MediaMetadata.KEY_TITLE).orEmpty()
        subtitle = metadata.getString(MediaMetadata.KEY_SUBTITLE).orEmpty()
    }

    fun clearNowPlaying() {
        GoogleCastStoppedQueue.clear()
        mediaStatus = null
        isPlaying = false
        currentPosition = 0L
        duration = 0L
        thumbnail = null
        title = ""
        subtitle = ""
    }

    /** Something else stopped the video: it stays here, so Play can bring it back. */
    fun keepStopped() {
        val last = lastPlaying ?: return clearNowPlaying()
        GoogleCastStoppedQueue.save(last.copy(positionMs = currentPosition))
        isPlaying = false
    }

    fun showLost() {
        val lost = GoogleCastStoppedQueue.stopped.value ?: return
        isPlaying = false
        currentPosition = lost.positionMs
        lost.media.streamDuration.takeIf { it > 0 }?.let { duration = it }
        showMetadataOf(lost.media)
    }

    fun keepFinished(client: RemoteMediaClient) {
        val media = client.mediaInfo ?: return clearNowPlaying()
        castManager.updateQueueItems()
        GoogleCastStoppedQueue.save(
            GoogleCastStoppedQueue.Stopped(
                media = media,
                positionMs = 0L,
                items = castManager.queueItems.value,
                currentItemId = GoogleCastQueueTracker.currentItemId(client),
                repeatMode = client.mediaStatus?.queueRepeatMode ?: MediaStatus.REPEAT_MODE_REPEAT_OFF,
                finished = true,
            ),
        )
        isPlaying = false
        currentPosition = 0L
    }

    // Position under the finger while dragging the seek bar; the device is only told on release.
    var dragPosition by remember { mutableStateOf<Float?>(null) }

    val mediaCallback = remember {
        object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                client?.let { safeClient ->
                    // While stopped, the screen keeps the stopped video so Play can bring it back,
                    // until another video is loaded on the receiver. A status sent just before the
                    // stop still shows the stopped one.
                    stoppedMedia?.let { stopped ->
                        if (!safeClient.playsOtherThan(stopped.media)) return
                        GoogleCastStoppedQueue.clear()
                    }
                    if (safeClient.wasCanceled()) {
                        keepStopped()
                        return
                    }
                    if (safeClient.failed()) {
                        clearNowPlaying()
                        return
                    }
                    // A finished receiver drops its media session, so play, seek and speed requests
                    // fail from here on. The video is kept like Stop keeps it and Play starts it over.
                    if (safeClient.finishedPlaying()) {
                        keepFinished(safeClient)
                        return
                    }
                    isPlaying = safeClient.isPlaying
                    currentPosition = safeClient.approximateStreamPosition
                    duration = receiverDuration(safeClient)
                    showMetadataOf(safeClient.mediaInfo)
                    GoogleCastStoppedQueue.snapshot(safeClient, currentPosition, castManager.queueItems.value)
                        ?.let { lastPlaying = it }
                    mediaStatus = safeClient.mediaStatus
                    currentSpeed = shownSpeed(safeClient.mediaStatus?.playbackRate?.toFloat(), castSpeed.current)
                }
            }

            // A queued episode starting may only announce its new metadata, not a status change.
            override fun onMetadataUpdated() = onStatusUpdated()

            override fun onQueueStatusUpdated() = onStatusUpdated()
        }
    }

    val isConnected = rememberConnectedCast() == ConnectedCast.GOOGLE_CAST
    // Without a session or a video there is nothing for the buttons to act on.
    val hasMedia = client != null && (mediaStatus != null || stoppedMedia != null)
    val isLost = !isConnected && lostDevice != null

    fun attachClient() {
        try {
            val sessionClient = castContext.sessionManager.currentCastSession?.remoteMediaClient
            // ON_PAUSE drops the callback even when the client stays the same, so it is always registered again.
            client?.unregisterCallback(mediaCallback)
            client = sessionClient
            sessionClient?.registerCallback(mediaCallback)
            mediaCallback.onStatusUpdated()
        } catch (e: Exception) {
            logcat("ExpandedController", LogPriority.ERROR) { "Error initializing cast client: ${e.message}" }
        }
    }

    // The session can end from the TV, the notification or another screen, so the controls follow it
    // instead of keeping the last client. Without a way to pick a device again there is nothing to show.
    LaunchedEffect(isConnected) {
        if (isConnected) {
            attachClient()
        } else {
            client?.unregisterCallback(mediaCallback)
            client = null
            // A lost device leaves its video and queue here to be continued.
            if (GoogleCastStoppedQueue.lostDevice.value != null) {
                showLost()
                return@LaunchedEffect
            }
            clearNowPlaying()
            castManager.updateQueueItems(emptyList())
            if (!canPickCastDevice(context)) onBackPressed()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> attachClient()

                Lifecycle.Event.ON_PAUSE -> {
                    client?.unregisterCallback(mediaCallback)
                }

                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            client?.unregisterCallback(mediaCallback)
        }
    }

    LaunchedEffect(isLost, stoppedMedia) {
        if (!isLost) return@LaunchedEffect
        if (stoppedMedia == null) clearNowPlaying() else showLost()
    }

    // Statuses are ignored while a video is stopped, so the one of a video sent again may have been missed.
    LaunchedEffect(stoppedMedia) {
        if (stoppedMedia == null) mediaCallback.onStatusUpdated()
    }

    // Callbacks bring metadata changes; this slow check only covers one that got lost.
    LaunchedEffect(client, stoppedMedia) {
        val visibleClient = client?.takeIf { stoppedMedia == null } ?: return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                delay(METADATA_FALLBACK_MS)
                showMetadataOf(visibleClient.mediaInfo)
            }
        }
    }

    // Everything else comes from the device's callbacks; only the clock needs a tick, and only
    // while the video plays and the screen is visible.
    LaunchedEffect(client, isPlaying, stoppedMedia) {
        val playingClient = client?.takeIf { isPlaying && stoppedMedia == null } ?: return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                currentPosition = playingClient.approximateStreamPosition
                delay(1000)
            }
        }
    }

    val pickDevice: () -> Unit = {
        if (context.appGraph.playerPreferences.googleCastCustomPicker().get()) {
            showDeviceSheet = true
        } else {
            castWhenConnected(context) {}
        }
    }

    // UI
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TopAppBar(
                navigationIcon = navigationIcon,
                title = {
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(
                            text = mediaStatus?.mediaInfo?.metadata?.getString(MediaMetadata.KEY_TITLE)
                                ?: title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = mediaStatus?.mediaInfo?.metadata?.getString(MediaMetadata.KEY_SUBTITLE)
                                ?: subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (isLost) CloseLostCastButton(onClose = { closeLostGoogleCast(context) })
                    IconButton(
                        onClick = { showSubtitleSettings = true },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(TLMR.strings.cast_subtitle_settings),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isConnected) {
                                showDisconnectDialog = true
                            } else {
                                pickDevice()
                            }
                        },
                        modifier = Modifier.animateContentSize(),
                    ) {
                        Icon(
                            imageVector = if (isConnected) {
                                Icons.Default.CastConnected
                            } else {
                                Icons.Default.Cast
                            },
                            contentDescription = "Cast",
                            tint = MaterialTheme.colorScheme.onSurface.copy(
                                alpha = if (isConnected) 1f else 0.7f,
                            ),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = if (isConnected) 1.1f else 1f
                                    scaleY = if (isConnected) 1.1f else 1f
                                }
                                .animateContentSize(),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                if (isLost && reconnecting) CastStatusPill(CastPlaybackStatus.CONNECTING)
                lostDevice?.takeIf { isLost && !reconnecting }?.let { device ->
                    LostDeviceCard(
                        deviceName = device.name,
                        onReconnect = { GoogleCastReconnection.start(context) },
                        secondaryAction = stringResource(TLMR.strings.cast_pick_other_device),
                        onSecondaryAction = pickDevice,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ),
                ) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CastTimeLabels(
                            positionSeconds = (dragPosition?.toLong() ?: currentPosition) / 1000.0,
                            durationSeconds = duration / 1000.0,
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Slider(
                                value = (dragPosition ?: currentPosition.toFloat()).coerceIn(0f, duration.toFloat()),
                                onValueChange = { dragPosition = it },
                                onValueChangeFinished = {
                                    dragPosition?.let { position ->
                                        client?.seek(MediaSeekOptions.Builder().setPosition(position.toLong()).build())
                                        currentPosition = position.toLong()
                                    }
                                    dragPosition = null
                                },
                                valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                                enabled = duration > 0 && stoppedMedia == null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                                ),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledIconButton(
                            enabled = castQueue.played.isNotEmpty(),
                            onClick = { castManager.previousVideo() },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = stringResource(TLMR.strings.cast_previous_video),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (castQueue.played.isNotEmpty()) 1f else DISABLED_ALPHA,
                                ),
                            )
                        }
                        FilledIconButton(
                            enabled = hasMedia && stoppedMedia == null,
                            onClick = { client?.seekBy(-10_000L) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = stringResource(TLMR.strings.cast_rewind_10s),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledIconButton(
                            enabled = hasMedia || (isLost && !reconnecting),
                            onClick = onPlay@{
                                if (isLost) return@onPlay GoogleCastReconnection.start(context)
                                val stopped = stoppedMedia
                                val safeClient = client
                                if (stopped != null && safeClient != null) {
                                    isPlaying = true
                                    currentPosition = stopped.positionMs
                                    safeClient.load(
                                        GoogleCastStoppedQueue.resumeRequest(stopped, currentSpeed.toDouble()),
                                    ).setResultCallback { result ->
                                        if (result.status.isSuccess) {
                                            GoogleCastStoppedQueue.clear()
                                            // The status of the reloaded video arrived while the stopped one was
                                            // kept, and a replay of the same video doesn't count as another one,
                                            // so it was skipped: read it again now.
                                            mediaCallback.onStatusUpdated()
                                        } else {
                                            isPlaying = false
                                            context.toast(TLMR.strings.cast_error_loading)
                                        }
                                    }
                                } else {
                                    val request = if (isPlaying) safeClient?.pause() else safeClient?.play()
                                    // Shown right away; the next status from the receiver confirms or corrects it.
                                    if (request != null) isPlaying = !isPlaying
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    isPlaying -> Icons.Default.Pause
                                    stoppedMedia?.finished == true -> Icons.Default.Replay
                                    else -> Icons.Default.PlayArrow
                                },
                                contentDescription = when {
                                    isPlaying -> stringResource(TLMR.strings.cast_pause)
                                    stoppedMedia?.finished == true -> stringResource(TLMR.strings.cast_play_again)
                                    else -> stringResource(TLMR.strings.cast_play)
                                },
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        }

                        FilledIconButton(
                            enabled = hasMedia && stoppedMedia == null,
                            onClick = { client?.seekBy(30_000L) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forward30,
                                contentDescription = stringResource(TLMR.strings.cast_forward_30s),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledIconButton(
                            enabled = castQueue.upcoming.isNotEmpty(),
                            onClick = { castManager.nextVideo() },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = stringResource(TLMR.strings.cast_next_video),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (castQueue.upcoming.isNotEmpty()) 1f else DISABLED_ALPHA,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledIconButton(
                            enabled = hasMedia,
                            onClick = { showSpeedDialog = true },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Text(
                                text = "${currentSpeed}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledIconButton(
                            enabled = hasMedia && stoppedMedia == null,
                            onClick = { showTracksDialog = true },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Subtitles,
                                contentDescription = stringResource(TLMR.strings.cast_tracks),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledIconButton(
                            onClick = { showQueueDialog = true },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = stringResource(TLMR.strings.queue),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledIconButton(
                            onClick = {
                                client?.let { safeClient ->
                                    GoogleCastStoppedQueue
                                        .snapshot(safeClient, currentPosition, castManager.queueItems.value)
                                        ?.let(GoogleCastStoppedQueue::save)
                                    isPlaying = false
                                    safeClient.stop()
                                }
                            },
                            enabled = stoppedMedia == null && client?.hasMediaSession() == true,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = stringResource(TLMR.strings.cast_stop_video),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        VolumeControl(castContext = castContext)
                    }
                }
            }
        }
    }

    if (showDeviceSheet) {
        CastSheet(castManager = castManager, viewModel = null, onDismissRequest = { showDeviceSheet = false })
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = { Text(stringResource(TLMR.strings.cast_end_session)) },
            text = { Text(stringResource(TLMR.strings.cast_end_session_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        castContext.sessionManager.endCurrentSession(true)
                        showDisconnectDialog = false
                    },
                ) {
                    Text(stringResource(TLMR.strings.cast_end_session_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text(stringResource(TLMR.strings.cast_end_session_cancel))
                }
            },
        )
    }

    if (showTracksDialog) {
        TracksSelectionDialog(
            client = client,
            castManager = castManager,
            onDismiss = { showTracksDialog = false },
        )
    }

    if (showSubtitleSettings) {
        SubtitleSettingsDialog(
            onDismissRequest = { showSubtitleSettings = false },
            initialSettings = castManager.getDefaultSubtitleSettings(),
            onSettingsChanged = { newSettings ->
                subtitleSettings = newSettings
                castManager.applySubtitleSettings(newSettings)
            },
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(stringResource(TLMR.strings.playback_speed)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CastPlaybackSpeed.SPEEDS.forEach { speed ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentSpeed = speed
                                    // A stopped receiver gets the speed with the load that resumes it.
                                    client?.takeIf { stoppedMedia == null }?.let { castSpeed.choose(it, speed) }
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${speed}x")
                            if (abs(speed - currentSpeed) < 0.01f) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text(stringResource(TLMR.strings.cast_close))
                }
            },
        )
    }

    if (showQueueDialog) {
        GoogleCastQueueSheet(
            client = client,
            castManager = castManager,
            onDismiss = { showQueueDialog = false },
        )
    }
}

@Composable
private fun VolumeControl(
    castContext: CastContext,
    modifier: Modifier = Modifier,
) {
    var showVolumeSheet by remember { mutableStateOf(false) }
    val session = castContext.sessionManager.currentCastSession
    FilledTonalIconButton(
        onClick = { showVolumeSheet = true },
        modifier = modifier,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Icon(
            imageVector = volumeIcon(session?.volume?.toFloat() ?: 1f, session?.isMute == true),
            contentDescription = stringResource(TLMR.strings.cast_volume),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
    if (showVolumeSheet) {
        GoogleCastVolumeSheet(castContext = castContext, onDismiss = { showVolumeSheet = false })
    }
}

@Composable
private fun TracksSelectionDialog(
    client: RemoteMediaClient?,
    castManager: CastManager,
    onDismiss: () -> Unit,
) {
    val tracks = remember(client) {
        client?.mediaStatus?.mediaInfo?.mediaTracks?.toList() ?: emptyList()
    }
    var activeTrackIds by remember(client) {
        mutableStateOf(client?.mediaStatus?.activeTrackIds?.toSet() ?: emptySet())
    }

    DisposableEffect(client) {
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                val currentActiveTrackIds = client?.mediaStatus?.activeTrackIds?.toSet() ?: emptySet()
                if (currentActiveTrackIds != activeTrackIds) {
                    activeTrackIds = currentActiveTrackIds
                    val hasSubtitleTracks = currentActiveTrackIds.any { id ->
                        tracks.find { it.id == id }?.type == MediaTrack.TYPE_TEXT
                    }

                    if (hasSubtitleTracks) {
                        castManager.applySubtitleSettings(castManager.getDefaultSubtitleSettings())
                    }
                }
            }
        }

        client?.registerCallback(callback)
        onDispose {
            client?.unregisterCallback(callback)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.cast_tracks)) },
        text = {
            LazyColumn {
                val subtitleTracks = tracks.filter { it.type == MediaTrack.TYPE_TEXT }
                val audioTracks = tracks.filter { it.type == MediaTrack.TYPE_AUDIO }

                if (subtitleTracks.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(TLMR.strings.cast_subtitles),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )

                        TrackItem(
                            track = null,
                            name = stringResource(TLMR.strings.cast_no_subtitles),
                            isSelected = !activeTrackIds.any { id ->
                                tracks.find { it.id == id }?.type == MediaTrack.TYPE_TEXT
                            },
                            onSelected = { selected ->
                                if (selected) {
                                    val newTrackIds = activeTrackIds.filter { id ->
                                        tracks.find { it.id == id }?.type != MediaTrack.TYPE_TEXT
                                    }.toSet()
                                    activeTrackIds = newTrackIds
                                    client?.setActiveMediaTracks(newTrackIds.toLongArray())
                                }
                            },
                        )
                    }

                    items(subtitleTracks) { track ->
                        TrackItem(
                            track = track,
                            name = track.name ?: "Unknown",
                            isSelected = track.id in activeTrackIds,
                            onSelected = { selected ->
                                val newTrackIds = if (selected) {
                                    activeTrackIds.plus(track.id)
                                } else {
                                    activeTrackIds.minus(track.id)
                                }
                                activeTrackIds = newTrackIds
                                client?.setActiveMediaTracks(newTrackIds.toLongArray())
                                if (selected) {
                                    castManager.applySubtitleSettings(castManager.getDefaultSubtitleSettings())
                                }
                            },
                        )
                    }
                }

                if (audioTracks.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(TLMR.strings.cast_audio_tracks),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }

                    items(audioTracks) { track ->
                        TrackItem(
                            track = track,
                            name = track.name ?: "Unknown",
                            isSelected = track.id in activeTrackIds,
                            onSelected = { selected ->
                                if (selected) {
                                    val otherAudioTracks = audioTracks.filter { it.id != track.id }
                                    val newTrackIds = activeTrackIds
                                        .minus(otherAudioTracks.map { it.id }.toSet())
                                        .plus(track.id)
                                    activeTrackIds = newTrackIds
                                    client?.setActiveMediaTracks(newTrackIds.toLongArray())
                                }
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(TLMR.strings.cast_close))
            }
        },
    )
}

@Composable
private fun TrackItem(
    track: MediaTrack?,
    name: String,
    isSelected: Boolean,
    onSelected: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelected(!isSelected) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@SuppressLint("DefaultLocale")
// The receiver knows the real length once it opens the stream; the sender's value is only an
// estimate taken from the local player and is 0 when it hadn't loaded the video yet. Both are -1
// while unknown.
private fun receiverDuration(client: RemoteMediaClient): Long =
    client.streamDuration.takeIf { it > 0 } ?: client.mediaInfo?.streamDuration?.coerceAtLeast(0L) ?: 0L

private fun RemoteMediaClient.playsOtherThan(media: MediaInfo): Boolean =
    hasMediaSession() &&
        playerState != MediaStatus.PLAYER_STATE_IDLE &&
        playerState != MediaStatus.PLAYER_STATE_UNKNOWN &&
        mediaInfo?.contentId != media.contentId

private fun RemoteMediaClient.finishedPlaying(): Boolean {
    val status = mediaStatus ?: return false
    return status.playerState == MediaStatus.PLAYER_STATE_IDLE &&
        status.idleReason == MediaStatus.IDLE_REASON_FINISHED
}

/** The video was stopped from elsewhere, such as the TV or another phone. */
private fun RemoteMediaClient.wasCanceled(): Boolean = endedBecause(MediaStatus.IDLE_REASON_CANCELED)

private fun RemoteMediaClient.failed(): Boolean = endedBecause(MediaStatus.IDLE_REASON_ERROR)

private fun RemoteMediaClient.endedBecause(idleReason: Int): Boolean {
    val status = mediaStatus ?: return false
    return status.playerState == MediaStatus.PLAYER_STATE_IDLE && status.idleReason == idleReason
}

private const val METADATA_FALLBACK_MS = 10_000L

private const val DISABLED_ALPHA = 0.38f
