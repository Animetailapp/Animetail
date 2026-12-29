package eu.kanade.tachiyomi.ui.player.cast.components

import android.annotation.SuppressLint
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.BasicAlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import coil3.compose.AsyncImage
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.canPickCastDevice
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.shownSpeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import logcat.LogPriority
import logcat.logcat
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGlassTier
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.appleGlass
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.i18n.stringResource
import java.util.concurrent.TimeUnit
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
    var showSubtitleSettings by remember { mutableStateOf(false) }
    var subtitleSettings by remember { mutableStateOf(SubtitleSettings()) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    val castSpeed = remember { CastPlaybackSpeed(context.appGraph.playerPreferences) }
    var currentSpeed by remember { mutableFloatStateOf(castSpeed.current) }
    var showQueueDialog by remember { mutableStateOf(false) }
    // Position under the finger while dragging the seek bar; the device is only told on release.
    var dragPosition by remember { mutableStateOf<Float?>(null) }

    val mediaCallback = remember {
        object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                client?.let { safeClient ->
                    isPlaying = safeClient.isPlaying
                    currentPosition = safeClient.approximateStreamPosition
                    duration = receiverDuration(safeClient)
                    thumbnail = safeClient.mediaInfo?.metadata?.images?.firstOrNull()?.url?.toString()
                    title = safeClient.mediaInfo?.metadata?.getString("title").orEmpty()
                    subtitle = safeClient.mediaInfo?.metadata?.getString("subtitle").orEmpty()
                    mediaStatus = safeClient.mediaStatus
                    currentSpeed = shownSpeed(safeClient.mediaStatus?.playbackRate?.toFloat(), castSpeed.current)
                }
            }
        }
    }

    val isConnected = rememberConnectedCast() == ConnectedCast.GOOGLE_CAST

    fun attachClient() {
        try {
            val sessionClient = castContext.sessionManager.currentCastSession?.remoteMediaClient
            if (sessionClient == client) return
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
            isPlaying = false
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

    LaunchedEffect(client) {
        while (isActive) {
            currentPosition = client?.approximateStreamPosition ?: 0L
            client?.let { duration = receiverDuration(it) }
            delay(1000)
        }
    }

    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val haptics = currentAppleHaptics()
    val ambientAlpha = if (accessibility.reduceTransparency) 0.08f else 0.22f

    // UI
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            appleColors.ambientHeroGlow.copy(alpha = ambientAlpha),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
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
                                style = AppleTypography.title2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = mediaStatus?.mediaInfo?.metadata?.getString(MediaMetadata.KEY_SUBTITLE)
                                    ?: subtitle,
                                style = AppleTypography.subheadline,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                haptics.lightImpact()
                                showSubtitleSettings = true
                            },
                            modifier = Modifier.applePressable(0.88f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = stringResource(TLMR.strings.cast_subtitle_settings),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.lightImpact()
                                showDisconnectDialog = true
                            },
                            modifier = Modifier
                                .applePressable(0.88f)
                                .animateContentSize(),
                        ) {
                            val isConnected = castContext.sessionManager.currentCastSession?.isConnected == true
                            Icon(
                                imageVector = if (isConnected) {
                                    Icons.Default.CastConnected
                                } else {
                                    Icons.Default.Cast
                                },
                                contentDescription = "Cast",
                                tint = if (isConnected) {
                                    appleColors.accent
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                },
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
                        containerColor = Color.Transparent,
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .shadow(elevation = 16.dp, shape = AppleShapes.Large, clip = false)
                            .clip(AppleShapes.Large)
                            .background(
                                color = appleColors.secondaryGroupedBackground,
                                shape = AppleShapes.Large,
                            )
                            .border(
                                width = 0.5.dp,
                                color = appleColors.separator,
                                shape = AppleShapes.Large,
                            ),
                    ) {
                        AsyncImage(
                            model = thumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDuration(dragPosition?.toLong() ?: currentPosition),
                                    style = AppleTypography.caption1.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDuration(duration),
                                    style = AppleTypography.caption1.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Slider(
                                    value = (dragPosition ?: currentPosition.toFloat()).coerceIn(
                                        0f,
                                        duration.toFloat(),
                                    ),
                                    onValueChange = { dragPosition = it },
                                    onValueChangeFinished = {
                                        dragPosition?.let { position ->
                                            haptics.lightImpact()
                                            client?.seek(
                                                MediaSeekOptions.Builder().setPosition(position.toLong()).build(),
                                            )
                                            currentPosition = position.toLong()
                                        }
                                        dragPosition = null
                                    },
                                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                                    enabled = duration > 0,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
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
                                onClick = {
                                    haptics.lightImpact()
                                    client?.let { remoteClient ->
                                        val queue = remoteClient.mediaQueue
                                        val currentItemId = remoteClient.currentItem?.itemId ?: return@let
                                        val currentIndex = (0 until queue.itemCount).find {
                                            queue.getItemAtIndex(it)?.itemId == currentItemId
                                        } ?: return@let

                                        if (currentIndex > 0) {
                                            remoteClient.queueJumpToItem(
                                                queue.getItemAtIndex(currentIndex - 1)?.itemId ?: return@let,
                                                null,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.applePressable(0.88f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = stringResource(TLMR.strings.cast_previous_video),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    client?.seek(
                                        MediaSeekOptions.Builder()
                                            .setPosition(currentPosition - 30000)
                                            .build(),
                                    )
                                },
                                modifier = Modifier.applePressable(0.88f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay30,
                                    contentDescription = stringResource(TLMR.strings.cast_rewind_30s),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    if (isPlaying) client?.pause() else client?.play()
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .size(64.dp)
                                    .applePressable(0.88f),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) {
                                        stringResource(TLMR.strings.cast_pause)
                                    } else {
                                        stringResource(TLMR.strings.cast_play)
                                    },
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    client?.seek(
                                        MediaSeekOptions.Builder()
                                            .setPosition(currentPosition + 30000)
                                            .build(),
                                    )
                                },
                                modifier = Modifier.applePressable(0.88f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forward30,
                                    contentDescription = stringResource(TLMR.strings.cast_forward_30s),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    client?.let { remoteClient ->
                                        val queue = remoteClient.mediaQueue
                                        val currentItemId = remoteClient.currentItem?.itemId ?: return@let
                                        val currentIndex = (0 until queue.itemCount).find {
                                            queue.getItemAtIndex(it)?.itemId == currentItemId
                                        } ?: return@let

                                        if (currentIndex < queue.itemCount - 1) {
                                            remoteClient.queueJumpToItem(
                                                queue.getItemAtIndex(currentIndex + 1)?.itemId ?: return@let,
                                                null,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.applePressable(0.88f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = stringResource(TLMR.strings.cast_next_video),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    showSpeedDialog = true
                                },
                                modifier = Modifier.applePressable(0.90f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Text(
                                    text = "${currentSpeed}x",
                                    style = AppleTypography.caption1.tabular().copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    showTracksDialog = true
                                },
                                modifier = Modifier.applePressable(0.90f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Subtitles,
                                    contentDescription = stringResource(TLMR.strings.cast_tracks),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    haptics.lightImpact()
                                    showQueueDialog = true
                                },
                                modifier = Modifier.applePressable(0.90f),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = appleColors.tertiaryGroupedBackground,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = stringResource(TLMR.strings.queue),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            VolumeControl(castContext = castContext)
                        }
                    }
                }
            }
        }
    }

    if (showDisconnectDialog) {
        BasicAlertDialog(onDismissRequest = { showDisconnectDialog = false }) {
            AlertDialogContent(
                title = { Text(stringResource(TLMR.strings.cast_end_session)) },
                text = { Text(stringResource(TLMR.strings.cast_end_session_message)) },
                buttons = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                haptics.lightImpact()
                                showDisconnectDialog = false
                            },
                            modifier = Modifier.applePressable(0.95f),
                        ) {
                            Text(stringResource(TLMR.strings.cast_end_session_cancel))
                        }
                        TextButton(
                            onClick = {
                                haptics.confirm()
                                castContext.sessionManager.endCurrentSession(true)
                                showDisconnectDialog = false
                            },
                            modifier = Modifier.applePressable(0.95f),
                        ) {
                            Text(stringResource(TLMR.strings.cast_end_session_confirm))
                        }
                    }
                },
            )
        }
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
        val speeds = CastPlaybackSpeed.SPEEDS
        BasicAlertDialog(onDismissRequest = { showSpeedDialog = false }) {
            AlertDialogContent(
                title = { Text(stringResource(TLMR.strings.playback_speed)) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        speeds.forEachIndexed { idx, speed ->
                            val isSelected = abs(speed - currentSpeed) < 0.01f
                            val rowInteraction = remember { MutableInteractionSource() }
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .applePressable(
                                            pressedScale = 0.98f,
                                            interactionSource = rowInteraction,
                                        )
                                        .clickable(
                                            interactionSource = rowInteraction,
                                            indication = null,
                                            onClick = {
                                                haptics.segmentTick()
                                                currentSpeed = speed
                                                client?.let { castSpeed.choose(it, speed) }
                                                showSpeedDialog = false
                                            },
                                        )
                                        .padding(vertical = 12.dp, horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        style = AppleTypography.subheadline.tabular().copy(
                                            fontWeight = if (isSelected) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                        ),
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
                                if (idx < speeds.lastIndex) {
                                    AppleInsetDivider(startIndent = 16.dp)
                                }
                            }
                        }
                    }
                },
                buttons = {
                    TextButton(
                        onClick = {
                            haptics.lightImpact()
                            showSpeedDialog = false
                        },
                        modifier = Modifier.applePressable(0.95f),
                    ) {
                        Text(stringResource(TLMR.strings.cast_close))
                    }
                },
            )
        }
    }

    if (showQueueDialog) {
        QueueDialog(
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
    val haptics = currentAppleHaptics()
    val appleColors = LocalAppleColors.current
    var showVolumeSlider by remember { mutableStateOf(false) }
    var volume by remember {
        mutableFloatStateOf(
            castContext.sessionManager.currentCastSession?.volume?.toFloat() ?: 1f,
        )
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier.align(Alignment.Center),
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptics.lightImpact()
                    showVolumeSlider = !showVolumeSlider
                },
                modifier = Modifier.applePressable(0.90f),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = appleColors.tertiaryGroupedBackground,
                ),
            ) {
                Icon(
                    imageVector = when {
                        volume == 0f -> Icons.AutoMirrored.Filled.VolumeOff
                        volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                        else -> Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = stringResource(TLMR.strings.cast_volume),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (showVolumeSlider) {
                Popup(
                    onDismissRequest = { showVolumeSlider = false },
                    offset = IntOffset(0, -100),
                ) {
                    Box(
                        modifier = Modifier
                            .width(280.dp)
                            .height(64.dp)
                            .appleGlass(
                                tier = AppleGlassTier.Bar,
                                shape = AppleShapes.Large,
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.segmentTick()
                                    val newVolume = (volume - 0.1f).coerceIn(0f, 1f)
                                    volume = newVolume
                                    castContext.sessionManager.currentCastSession?.volume = newVolume.toDouble()
                                },
                                modifier = Modifier.size(32.dp).applePressable(0.88f),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                    contentDescription = stringResource(TLMR.strings.cast_volume_down),
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Slider(
                                    value = volume,
                                    onValueChange = { newVolume ->
                                        volume = newVolume
                                        castContext.sessionManager.currentCastSession?.volume = newVolume.toDouble()
                                    },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                                    ),
                                )
                            }

                            IconButton(
                                onClick = {
                                    haptics.segmentTick()
                                    val newVolume = (volume + 0.1f).coerceIn(0f, 1f)
                                    volume = newVolume
                                    castContext.sessionManager.currentCastSession?.volume = newVolume.toDouble()
                                },
                                modifier = Modifier.size(32.dp).applePressable(0.88f),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(TLMR.strings.cast_volume_up),
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Text(
                                text = "${(volume * 100).toInt()}%",
                                style = AppleTypography.caption1.tabular(),
                                modifier = Modifier.width(44.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueDialog(
    client: RemoteMediaClient?,
    castManager: CastManager,
    onDismiss: () -> Unit,
) {
    val queueItems by castManager.queueItems.collectAsState()
    LaunchedEffect(client) {
        client?.registerCallback(object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                castManager.updateQueueItems()
            }

            override fun onMetadataUpdated() {
                castManager.updateQueueItems()
            }

            override fun onQueueStatusUpdated() {
                castManager.updateQueueItems()
            }

            override fun onPreloadStatusUpdated() {
                castManager.updateQueueItems()
            }
        })
        client?.requestStatus()
    }

    LaunchedEffect(Unit) {
        while (true) {
            castManager.updateQueueItems()
            delay(1000)
        }
    }

    val haptics = currentAppleHaptics()
    BasicAlertDialog(onDismissRequest = onDismiss) {
        AlertDialogContent(
            title = { Text(stringResource(TLMR.strings.queue)) },
            text = {
                if (queueItems.isEmpty() && client?.hasMediaSession() != true) {
                    Text(
                        text = stringResource(TLMR.strings.empty_queue),
                        style = AppleTypography.subheadline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        client?.mediaInfo?.let { currentMediaInfo ->
                            item {
                                ExpandedControllerQueueItem(
                                    item = MediaQueueItem.Builder(currentMediaInfo).build(),
                                    castManager = castManager,
                                    currentIndex = -1,
                                    totalItems = queueItems.size,
                                    isCurrentItem = true,
                                    onMoveUp = { },
                                    onMoveDown = { },
                                )
                            }
                        }

                        itemsIndexed(queueItems.filter { it.itemId != client?.currentItem?.itemId }) { index, item ->
                            ExpandedControllerQueueItem(
                                item = item,
                                castManager = castManager,
                                currentIndex = index,
                                totalItems = queueItems.size - 1,
                                isCurrentItem = false,
                                onMoveUp = { castManager.moveQueueItem(item.itemId, index - 1) },
                                onMoveDown = { castManager.moveQueueItem(item.itemId, index + 1) },
                            )
                        }
                    }
                }
            },
            buttons = {
                TextButton(
                    onClick = {
                        haptics.lightImpact()
                        onDismiss()
                    },
                    modifier = Modifier.applePressable(0.95f),
                ) {
                    Text(stringResource(TLMR.strings.cast_close))
                }
            },
        )
    }
}

@Composable
private fun ExpandedControllerQueueItem(
    item: MediaQueueItem,
    castManager: CastManager,
    currentIndex: Int,
    totalItems: Int,
    isCurrentItem: Boolean = false,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrentItem) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = MaterialTheme.shapes.small,
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isCurrentItem) {
            Column {
                IconButton(
                    onClick = onMoveUp,
                    enabled = currentIndex > 0,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "",
                        tint = if (currentIndex > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        },
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = currentIndex < totalItems - 1,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "",
                        tint = if (currentIndex < totalItems - 1) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        },
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.media?.metadata?.getString(MediaMetadata.KEY_TITLE) ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isCurrentItem) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.media?.metadata?.getString(MediaMetadata.KEY_SUBTITLE) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = if (isCurrentItem) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!isCurrentItem) {
            IconButton(
                onClick = {
                    castManager.removeQueueItem(item.itemId)
                    castManager.updateQueueItems()
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(TLMR.strings.cast_remove_from_queue),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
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

    val haptics = currentAppleHaptics()
    BasicAlertDialog(onDismissRequest = onDismiss) {
        AlertDialogContent(
            title = { Text(stringResource(TLMR.strings.cast_tracks)) },
            text = {
                LazyColumn {
                    val subtitleTracks = tracks.filter { it.type == MediaTrack.TYPE_TEXT }
                    val audioTracks = tracks.filter { it.type == MediaTrack.TYPE_AUDIO }

                    if (subtitleTracks.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(TLMR.strings.cast_subtitles),
                                style = AppleTypography.headline,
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
                                style = AppleTypography.headline,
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
            buttons = {
                TextButton(
                    onClick = {
                        haptics.lightImpact()
                        onDismiss()
                    },
                    modifier = Modifier.applePressable(0.95f),
                ) {
                    Text(stringResource(TLMR.strings.cast_close))
                }
            },
        )
    }
}

@Composable
private fun TrackItem(
    track: MediaTrack?,
    name: String,
    isSelected: Boolean,
    onSelected: (Boolean) -> Unit,
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .applePressable(
                pressedScale = 0.98f,
                interactionSource = interactionSource,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.segmentTick()
                    onSelected(!isSelected)
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = AppleTypography.subheadline.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            ),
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
private fun formatDuration(milliseconds: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(milliseconds)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds) % 60

    return when {
        hours > 0 -> String.format("%d:%02d:%02d", hours, minutes, seconds)
        else -> String.format("%02d:%02d", minutes, seconds)
    }
}

// The receiver knows the real length once it opens the stream; the sender's value is only an
// estimate taken from the local player and is 0 when it hadn't loaded the video yet. Both are -1
// while unknown.
private fun receiverDuration(client: RemoteMediaClient): Long =
    client.streamDuration.takeIf { it > 0 } ?: client.mediaInfo?.streamDuration?.coerceAtLeast(0L) ?: 0L
