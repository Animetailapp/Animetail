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

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import dev.vivvvek.seeker.Segment
import eu.kanade.presentation.more.settings.screen.player.custombutton.getButtons
import eu.kanade.presentation.theme.playerRippleConfiguration
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.Dialogs
import eu.kanade.tachiyomi.ui.player.LongPressGesture
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.PlayerUpdates
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.VideoAspect
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import eu.kanade.tachiyomi.ui.player.controls.components.BrightnessOverlay
import eu.kanade.tachiyomi.ui.player.controls.components.BrightnessSlider
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.MAX_SPEED
import eu.kanade.tachiyomi.ui.player.controls.components.MIN_SPEED
import eu.kanade.tachiyomi.ui.player.controls.components.SeekbarWithTimers
import eu.kanade.tachiyomi.ui.player.controls.components.SpeedSlider
import eu.kanade.tachiyomi.ui.player.controls.components.TextPlayerUpdate
import eu.kanade.tachiyomi.ui.player.controls.components.ThumbnailPreview
import eu.kanade.tachiyomi.ui.player.controls.components.VolumeSlider
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.toFixed
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.utils.PlayerWindowLayout
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import mihon.app.di.appGraph
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.entries.anime.LocalAnimeSource

@Suppress("CompositionLocalAllowlist")
val LocalPlayerButtonsClickEvent = staticCompositionLocalOf { {} }

@Composable
fun PlayerControls(
    viewModel: PlayerViewModel,
    castManager: CastManager,
    windowLayout: StateFlow<PlayerWindowLayout>,
    onBackPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout by windowLayout.collectAsState()
    var showCastSheet by remember { mutableStateOf(false) }
    val castState by castManager.castState.collectAsState()
    val isSendingToCast by castManager.isLoading.collectAsState()

    val context = androidx.compose.ui.platform.LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val spacing = MaterialTheme.padding
    val playerPreferences = remember { appGraph.playerPreferences }
    val gesturePreferences = remember { appGraph.gesturePreferences }
    val audioPreferences = remember { appGraph.audioPreferences }
    val subtitlePreferences = remember { appGraph.subtitlePreferences }
    val interactionSource = remember { MutableInteractionSource() }
    val playerReduceMotion by playerPreferences.reduceMotion().collectAsState()
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion || playerReduceMotion
    val controlsShown by viewModel.controlsShown.collectAsState()
    // True while controls are hidden/shown around a hold-for-speed press: slide animations are skipped, only fade.
    var controlsFadeOnly by remember { mutableStateOf(false) }
    val controlsFadeInSpec: FiniteAnimationSpec<Float> = if (controlsFadeOnly) {
        tween(durationMillis = 250, easing = LinearOutSlowInEasing)
    } else {
        playerControlsEnterAnimationSpec(reduceMotion)
    }
    val slideControls = !reduceMotion && !controlsFadeOnly
    val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
    val aspectRatio by playerPreferences.aspectState().collectAsState()
    val areControlsLocked by viewModel.areControlsLocked.collectAsState()
    val seekBarShown by viewModel.seekBarShown.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingEpisode by viewModel.isLoadingEpisode.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val isSeeking by viewModel.isSeeking.collectAsState()
    val paused by viewModel.paused.collectAsState()
    val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
    val swipeSeekLiveVideo by gesturePreferences.swipeSeekLiveVideo().collectAsState()
    val seekBarLiveVideo by gesturePreferences.seekBarLiveVideo().collectAsState()
    val isPreviewingSeekBar = seekBarLiveVideo && isSeeking && gestureSeekAmount == null
    // Moving the video pauses it and loads every position, which would make the middle controls blink.
    val isLoadingShown = isLoading && !isPreviewingSeekBar
    var isPausedShown by remember { mutableStateOf(paused) }
    if (!isPreviewingSeekBar) isPausedShown = paused
    val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
    val showDoubleTapOvals by playerPreferences.showDoubleTapOvals().collectAsState()
    val showSeekIcon by playerPreferences.showSeekIcon().collectAsState()
    val showSeekTime by playerPreferences.showSeekTimeWhileSeeking().collectAsState()
    val seekText by viewModel.seekText.collectAsState()
    val currentChapter by viewModel.currentChapter.collectAsState()
    val indexedChapters by viewModel.chapters.collectAsState()
    val currentBrightness by viewModel.currentBrightness.collectAsState()

    val playerTimeToDisappear by playerPreferences.playerTimeToDisappear().collectAsState()
    val longPressGesture by gesturePreferences.longPressGesture().collectAsState()
    var resetControls by remember { mutableStateOf(true) }

    val customButtons by viewModel.customButtons.collectAsState()
    val customButton by viewModel.primaryButton.collectAsState()

    val chapters = remember(indexedChapters) {
        indexedChapters.map { it.toSegment() }.toImmutableList()
    }

    LaunchedEffect(
        controlsShown,
        paused,
        isSeeking,
        resetControls,
    ) {
        if (controlsShown && !paused && !isSeeking) {
            delay(playerTimeToDisappear.toLong())
            viewModel.hideControls()
        }
    }

    val transparentOverlayState = animateFloatAsState(
        targetValue = if (controlsShown && !areControlsLocked) 0.55f else 0f,
        animationSpec = playerControlsExitAnimationSpec(reduceMotion),
        label = "controls_transparent_overlay",
    )
    val scrimBrush = remember {
        Brush.verticalGradient(
            Pair(0f, Color.Black),
            Pair(.2f, Color.Transparent),
            Pair(.7f, Color.Transparent),
            Pair(1f, Color.Black),
        )
    }
    GestureHandler(
        viewModel = viewModel,
        interactionSource = interactionSource,
        onControlsFadeOnlyChange = { controlsFadeOnly = it },
    )
    DoubleTapToSeekOvals(
        doubleTapSeekAmount,
        seekText,
        showDoubleTapOvals,
        showSeekIcon,
        showSeekTime,
        interactionSource,
    )
    CompositionLocalProvider(
        LocalRippleConfiguration provides playerRippleConfiguration,
        LocalPlayerButtonsClickEvent provides { resetControls = !resetControls },
        LocalContentColor provides Color.White,
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Ltr,
        ) {
            // In tabletop the controls take the pane below the hinge; the video stays above it.
            val controlsTop = with(LocalDensity.current) { layout.tabletop?.controlsTopPx?.toDp() } ?: 0.dp
            ConstraintLayout(
                modifier = modifier
                    .fillMaxSize()
                    .padding(top = controlsTop)
                    .drawBehind {
                        val alpha = transparentOverlayState.value
                        if (alpha > 0f) {
                            drawRect(brush = scrimBrush, alpha = alpha)
                        }
                    }
                    // Keep the seek bar and button rows readable on very wide or unfolded screens.
                    .wrapContentWidth()
                    .widthIn(max = layout.controlsMaxWidthDp?.dp ?: Dp.Unspecified)
                    .fillMaxSize()
                    .padding(horizontal = MaterialTheme.padding.medium),
            ) {
                val (
                    topLeftControls, topRightControls, castButton,
                    volumeSlider, brightnessSlider, speedSlider,
                    unlockControlsButton,
                    bottomRightControls, bottomLeftControls,
                    centerControls, thumbnail, seekbar, playerUpdates,
                ) = createRefs()

                val hasPreviousEpisode by viewModel.hasPreviousEpisode.collectAsState()
                val hasNextEpisode by viewModel.hasNextEpisode.collectAsState()
                val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
                val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
                val isSpeedSliderShown by viewModel.isSpeedSliderShown.collectAsState()
                val swipeSpeed by viewModel.playbackSpeed.collectAsState()
                val brightness by viewModel.currentBrightness.collectAsState()
                val volume by viewModel.currentVolume.collectAsState()
                val mpvVolume by viewModel.currentMPVVolume.collectAsState()
                val swapVolumeAndBrightness by gesturePreferences.swapVolumeBrightness().collectAsState()

                LaunchedEffect(volume, mpvVolume, isVolumeSliderShown) {
                    delay(2000)
                    if (isVolumeSliderShown) viewModel.isVolumeSliderShown.update { false }
                }
                LaunchedEffect(brightness, isBrightnessSliderShown) {
                    delay(2000)
                    if (isBrightnessSliderShown) viewModel.isBrightnessSliderShown.update { false }
                }
                LaunchedEffect(swipeSpeed, isSpeedSliderShown) {
                    delay(2000)
                    if (isSpeedSliderShown) viewModel.isSpeedSliderShown.update { false }
                }
                AnimatedVisibility(
                    isBrightnessSliderShown,
                    enter =
                    if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) {
                            if (swapVolumeAndBrightness) -it else it
                        } +
                            fadeIn(
                                playerControlsEnterAnimationSpec(reduceMotion),
                            )
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    },
                    exit =
                    if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) {
                            if (swapVolumeAndBrightness) -it else it
                        } +
                            fadeOut(
                                playerControlsExitAnimationSpec(reduceMotion),
                            )
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(brightnessSlider) {
                        if (swapVolumeAndBrightness) {
                            start.linkTo(parent.start, spacing.medium)
                        } else {
                            end.linkTo(parent.end, spacing.medium)
                        }
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    BrightnessSlider(
                        brightness = brightness,
                        positiveRange = 0f..1f,
                        negativeRange = 0f..0.75f,
                    )
                }

                AnimatedVisibility(
                    isVolumeSliderShown,
                    enter =
                    if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) {
                            if (swapVolumeAndBrightness) it else -it
                        } +
                            fadeIn(
                                playerControlsEnterAnimationSpec(reduceMotion),
                            )
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    },
                    exit =
                    if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) {
                            if (swapVolumeAndBrightness) it else -it
                        } +
                            fadeOut(
                                playerControlsExitAnimationSpec(reduceMotion),
                            )
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(volumeSlider) {
                        if (swapVolumeAndBrightness) {
                            end.linkTo(parent.end, spacing.medium)
                        } else {
                            start.linkTo(parent.start, spacing.medium)
                        }
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    val boostCap by audioPreferences.volumeBoostCap().collectAsState()
                    val displayVolumeAsPercentage by playerPreferences.displayVolPer().collectAsState()
                    VolumeSlider(
                        volume = volume,
                        mpvVolume = mpvVolume,
                        range = 0..viewModel.maxVolume,
                        boostRange = if (boostCap > 0) 0..audioPreferences.volumeBoostCap().get() else null,
                        displayAsPercentage = displayVolumeAsPercentage,
                    )
                }

                AnimatedVisibility(
                    isSpeedSliderShown,
                    enter = fadeIn(playerControlsEnterAnimationSpec(reduceMotion)),
                    exit = fadeOut(playerControlsExitAnimationSpec(reduceMotion)),
                    // Beside the play/pause row rather than over it, as controls may be shown while swiping.
                    modifier = Modifier.constrainAs(speedSlider) {
                        linkTo(centerControls.end, parent.end)
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    SpeedSlider(
                        speed = swipeSpeed,
                        range = MIN_SPEED..MAX_SPEED,
                    )
                }

                LaunchedEffect(currentPlayerUpdate, aspectRatio) {
                    if (currentPlayerUpdate is PlayerUpdates.HoldSpeed || currentPlayerUpdate is PlayerUpdates.None) {
                        return@LaunchedEffect
                    }
                    delay(2000)
                    viewModel.playerUpdate.update { PlayerUpdates.None }
                }
                // Keep the last real update so its content stays visible while the exit animation runs.
                val lastPlayerUpdate = remember { mutableStateOf<PlayerUpdates>(PlayerUpdates.None) }
                if (currentPlayerUpdate !is PlayerUpdates.None) lastPlayerUpdate.value = currentPlayerUpdate
                AnimatedVisibility(
                    currentPlayerUpdate !is PlayerUpdates.None,
                    enter = if (reduceMotion) {
                        fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(tween(durationMillis = 250)) + scaleIn(
                            tween(durationMillis = 250),
                            initialScale = 0.85f,
                        )
                    },
                    exit = if (reduceMotion) {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(tween(durationMillis = 250)) + scaleOut(
                            tween(durationMillis = 250),
                            targetScale = 0.85f,
                        )
                    },
                    modifier = Modifier.constrainAs(playerUpdates) {
                        linkTo(parent.start, parent.end)
                        linkTo(parent.top, parent.bottom, bias = 0.2f)
                    },
                ) {
                    val shownUpdate = lastPlayerUpdate.value
                    when (shownUpdate) {
                        is PlayerUpdates.HoldSpeed -> TextPlayerUpdate(formatHoldSpeed(shownUpdate.speed))

                        is PlayerUpdates.AspectRatio -> TextPlayerUpdate(stringResource(aspectRatio.titleRes))

                        is PlayerUpdates.ShowText -> TextPlayerUpdate(shownUpdate.value)

                        is PlayerUpdates.ShowTextResource -> TextPlayerUpdate(
                            stringResource(shownUpdate.textResource),
                        )

                        else -> {}
                    }
                }

                AnimatedVisibility(
                    controlsShown && areControlsLocked,
                    enter = fadeIn(playerControlsEnterAnimationSpec(reduceMotion)),
                    exit = fadeOut(playerControlsExitAnimationSpec(reduceMotion)),
                    modifier = Modifier.constrainAs(unlockControlsButton) {
                        top.linkTo(parent.top, spacing.medium)
                        start.linkTo(parent.start, spacing.medium)
                    },
                ) {
                    ControlsButton(
                        icon = Icons.Filled.Lock,
                        onClick = { viewModel.unlockControls() },
                        smoked = true,
                    )
                }
                AnimatedVisibility(
                    visible =
                    ((controlsShown && !areControlsLocked) || gestureSeekAmount != null) ||
                        isLoadingShown ||
                        isLoadingEpisode,
                    enter = fadeIn(controlsFadeInSpec),
                    exit = fadeOut(playerControlsExitAnimationSpec(reduceMotion)),
                    modifier = Modifier.constrainAs(centerControls) {
                        end.linkTo(parent.absoluteRight)
                        start.linkTo(parent.absoluteLeft)
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    val showLoadingCircle by playerPreferences.showLoadingCircle().collectAsState()
                    MiddlePlayerControls(
                        hasPrevious = hasPreviousEpisode,
                        onSkipPrevious = { viewModel.changeEpisode(true) },
                        hasNext = hasNextEpisode,
                        onSkipNext = { viewModel.changeEpisode(false) },
                        isLoading = isLoadingShown,
                        isLoadingEpisode = isLoadingEpisode,
                        controlsShown = controlsShown,
                        areControlsLocked = areControlsLocked,
                        showLoadingCircle = showLoadingCircle,
                        paused = isPausedShown,
                        gestureSeekAmount = gestureSeekAmount,
                        onPlayPauseClick = viewModel::pauseUnpause,
                        enter = fadeIn(playerControlsEnterAnimationSpec(reduceMotion)),
                        exit = fadeOut(playerControlsExitAnimationSpec(reduceMotion)),
                    )
                }

                AnimatedVisibility(
                    visible = (controlsShown || seekBarShown) && !areControlsLocked,
                    enter = if (slideControls) {
                        slideInVertically(playerControlsEnterOffsetSpec(reduceMotion)) { it } +
                            fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(controlsFadeInSpec)
                    },
                    exit = if (slideControls) {
                        slideOutVertically(playerControlsExitOffsetSpec(reduceMotion)) { it } +
                            fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(seekbar) {
                        bottom.linkTo(parent.bottom, spacing.medium)
                    },
                ) {
                    PlayerSeekbarWithTimers(
                        viewModel = viewModel,
                        playerPreferences = playerPreferences,
                        gesturePreferences = gesturePreferences,
                        isGestureSeeking = gestureSeekAmount != null,
                        isSeeking = isSeeking,
                        duration = duration,
                        seekBarLiveVideo = seekBarLiveVideo,
                        chapters = chapters,
                    )
                }

                val mediaTitle by viewModel.mediaTitle.collectAsState()
                val animeTitle by viewModel.animeTitle.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (slideControls) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) { -it } +
                            fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(controlsFadeInSpec)
                    },
                    exit = if (slideControls) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) { -it } +
                            fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(topLeftControls) {
                        top.linkTo(parent.top, spacing.medium)
                        start.linkTo(parent.start)
                        width = Dimension.fillToConstraints
                        end.linkTo(topRightControls.start)
                    },
                ) {
                    TopLeftPlayerControls(
                        animeTitle = animeTitle,
                        mediaTitle = mediaTitle,
                        onTitleClick = { viewModel.showEpisodeListDialog() },
                        onBackClick = onBackPress,
                    )
                }
                // Top right controls
                val autoPlayEnabled by playerPreferences.autoplayEnabled().collectAsState()
                val isEpisodeOnline by viewModel.isEpisodeOnline.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (slideControls) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) { it } +
                            fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(controlsFadeInSpec)
                    },
                    exit = if (slideControls) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) { it } +
                            fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(topRightControls) {
                        top.linkTo(parent.top, spacing.medium)
                        end.linkTo(parent.end)
                    },
                ) {
                    TopRightPlayerControls(
                        autoPlayEnabled = autoPlayEnabled,
                        onToggleAutoPlay = { viewModel.setAutoPlay(it) },
                        onSubtitlesClick = { viewModel.showSheet(Sheets.SubtitleTracks) },
                        onSubtitlesLongClick = { viewModel.showPanel(Panels.SubtitleSettings) },
                        onAudioClick = { viewModel.showSheet(Sheets.AudioTracks) },
                        onAudioLongClick = { viewModel.showPanel(Panels.AudioDelay) },
                        onQualityClick = { viewModel.showSheet(Sheets.QualityTracks) },
                        isEpisodeOnline = isEpisodeOnline,
                        onMoreClick = { viewModel.showSheet(Sheets.More) },
                        onMoreLongClick = { viewModel.showPanel(Panels.VideoFilters) },
                        castState = castState,
                        onCastClick = { showCastSheet = true },
                        isCastEnabled = { playerPreferences.enableCast().get() },
                        useGoogleCastButton = castManager.backend == CastBackend.GOOGLE_CAST,
                        onSendToCastClick = { castManager.loadRemoteMedia() },
                        isSendingToCast = isSendingToCast,
                    )
                }
                // Bottom right controls
                val skipIntroButton by viewModel.skipIntroText.collectAsState()
                val customButtonTitle by viewModel.primaryButtonTitle.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (slideControls) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) { it } +
                            fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(controlsFadeInSpec)
                    },
                    exit = if (slideControls) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) { it } +
                            fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(bottomRightControls) {
                        bottom.linkTo(seekbar.top)
                        end.linkTo(seekbar.end)
                    },
                ) {
                    val activity = LocalContext.current as PlayerActivity
                    val isVideoZoomed by viewModel.videoZoom.isZoomed.collectAsState()
                    BottomRightPlayerControls(
                        mpv = viewModel.mpv,
                        customButton = customButton,
                        customButtonTitle = customButtonTitle,
                        skipIntroButton = skipIntroButton,
                        onPressSkipIntroButton = viewModel::onSkipIntro,
                        isVideoZoomed = isVideoZoomed,
                        onResetZoomClick = viewModel::resetVideoZoom,
                        isPipAvailable = activity.isPipSupportedAndEnabled,
                        onPipClick = {
                            if (!viewModel.isLoadingEpisode.value) {
                                activity.enterPictureInPictureMode(activity.createPipParams())
                            }
                        },
                        onAspectClick = {
                            viewModel.changeVideoAspect(
                                when (aspectRatio) {
                                    VideoAspect.Fit -> VideoAspect.Stretch
                                    VideoAspect.Stretch -> VideoAspect.Crop
                                    VideoAspect.Crop -> VideoAspect.Fit
                                },
                            )
                        },
                    )
                }
                // Bottom left controls
                val playbackSpeed by viewModel.playbackSpeed.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (slideControls) {
                        slideInHorizontally(playerControlsEnterOffsetSpec(reduceMotion)) { -it } +
                            fadeIn(playerControlsEnterAnimationSpec(reduceMotion))
                    } else {
                        fadeIn(controlsFadeInSpec)
                    },
                    exit = if (slideControls) {
                        slideOutHorizontally(playerControlsExitOffsetSpec(reduceMotion)) { -it } +
                            fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    } else {
                        fadeOut(playerControlsExitAnimationSpec(reduceMotion))
                    },
                    modifier = Modifier.constrainAs(bottomLeftControls) {
                        bottom.linkTo(seekbar.top)
                        start.linkTo(seekbar.start)
                        width = Dimension.fillToConstraints
                        end.linkTo(bottomRightControls.start)
                    },
                ) {
                    BottomLeftPlayerControls(
                        playbackSpeed,
                        currentChapter = currentChapter?.toSegment(),
                        onLockControls = viewModel::lockControls,
                        onCycleRotation = viewModel::cycleScreenRotations,
                        onPlaybackSpeedChange = {
                            viewModel.mpv.setPropertyDouble("speed", it.toDouble())
                        },
                        onOpenSheet = viewModel::showSheet,
                    )
                }

                val thumbnailImage by viewModel.thumbnailImage.collectAsState()
                PlayerThumbnailPreview(
                    viewModel = viewModel,
                    visible = isSeeking && !isPreviewingSeekBar && !(swipeSeekLiveVideo && gestureSeekAmount != null),
                    image = thumbnailImage,
                    durationS = duration.toLong(),
                    chapters = chapters,
                    modifier = Modifier.fillMaxWidth().constrainAs(thumbnail) {
                        bottom.linkTo(seekbar.top, spacing.medium)
                    },
                )
            }
        }

        val sheetShown by viewModel.sheetShown.collectAsState()
        val dismissSheet by viewModel.dismissSheet.collectAsState()
        val subtitles by viewModel.subtitleTracks.collectAsState()
        val selectedSubtitles by viewModel.selectedSubtitles.collectAsState()
        val onlineSubtitles by viewModel.onlineSubtitlesState.collectAsState()
        val audioTracks by viewModel.audioTracks.collectAsState()
        val selectedAudio by viewModel.selectedAudio.collectAsState()
        val isLoadingHosters by viewModel.isLoadingHosters.collectAsState()
        val hosterState by viewModel.hosterState.collectAsState()
        val videoDownload by viewModel.videoDownload.collectAsState()
        val disabledHostersPref by playerPreferences.disabledHosters().collectAsState()
        val disabledHosters = remember(disabledHostersPref) { HosterPriority.parseNames(disabledHostersPref).toSet() }
        val videoOptionOrderPref by playerPreferences.videoOptionPriority().collectAsState()
        val disabledVideoOptionsPref by playerPreferences.disabledVideoOptions().collectAsState()
        val expandedState by viewModel.hosterExpandedList.collectAsState()
        val selectedHosterVideoIndex by viewModel.selectedHosterVideoIndex.collectAsState()
        val decoder by viewModel.currentDecoder.collectAsState()
        val speed by viewModel.playbackSpeed.collectAsState()
        val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()
        val showSubtitles by subtitlePreferences.screenshotSubtitles().collectAsState()
        val currentSource by viewModel.currentSource.collectAsState()
        val showFailedHosters by playerPreferences.showFailedHosters().collectAsState()
        val emptyHosters by playerPreferences.showEmptyHosters().collectAsState()

        PlayerSheets(
            mpv = viewModel.mpv,
            sheetShown = sheetShown,
            subtitles = subtitles.toImmutableList(),
            selectedSubtitles = selectedSubtitles.toList().toImmutableList(),
            onAddSubtitle = viewModel::addSubtitle,
            onSelectSubtitle = viewModel::selectSub,
            onlineSubtitles = onlineSubtitles,
            onOpenOnlineSubtitles = viewModel::openOnlineSubtitles,
            onSearchOnlineSubtitles = viewModel::searchOnlineSubtitles,
            onPickOnlineSubtitle = viewModel::pickOnlineSubtitle,
            onOpenOnlineSubtitleSettings = {
                viewModel.showSheet(Sheets.None)
                context.startActivity(MainActivity.subtitleSettingsIntent(context))
            },
            audioTracks = audioTracks.toImmutableList(),
            selectedAudio = selectedAudio,
            onAddAudio = viewModel::addAudio,
            onSelectAudio = viewModel::selectAudio,

            isLoadingHosters = isLoadingHosters,

            hosterState = hosterState,
            expandedState = expandedState,
            selectedVideoIndex = selectedHosterVideoIndex,
            onClickHoster = viewModel::onHosterClicked,
            onReloadHoster = viewModel::onHosterReloadClicked,
            onClickVideo = viewModel::onVideoClicked,
            onDownloadVideo = viewModel::onVideoDownloadClicked,
            onCheckVideo = viewModel::checkFailedVideo,
            videoDownload = videoDownload,
            onCancelDownload = viewModel::cancelEpisodeDownload,
            onReloadHosters = viewModel::reloadHostersWithoutCache,
            onEditHosterPriority = { viewModel.showSheet(Sheets.HosterPriority) },
            disabledHosters = disabledHosters,
            videoOptionOrder = remember(videoOptionOrderPref) { HosterPriority.parseNames(videoOptionOrderPref) },
            disabledVideoOptions = remember(disabledVideoOptionsPref) {
                HosterPriority.parseNames(disabledVideoOptionsPref).toSet()
            },
            onSaveHosterPriority = { choice ->
                viewModel.updateHosterPriority(choice)
                viewModel.showSheet(Sheets.QualityTracks)
            },
            displayHosters = Pair(showFailedHosters, emptyHosters),

            chapter = currentChapter?.toSegment(),
            chapters = chapters,
            onSeekToChapter = {
                viewModel.selectChapter(it)
                viewModel.dismissSheet()
                viewModel.unpause()
            },
            decoder = decoder,
            onUpdateDecoder = viewModel::updateDecoder,
            speed = speed,
            onSpeedChange = { viewModel.mpv.setPropertyDouble("speed", it.toFixed(2).toDouble()) },
            sleepTimerTimeRemaining = sleepTimerTimeRemaining,
            onStartSleepTimer = viewModel::startTimer,
            buttons = customButtons.getButtons().toImmutableList(),
            showScreenshotButton = longPressGesture != LongPressGesture.Screenshot,
            onOpenScreenshot = {
                viewModel.pause()
                viewModel.showSheet(Sheets.Screenshot)
            },
            isLocalSource = currentSource?.id == LocalAnimeSource.ID,
            showSubtitles = showSubtitles,
            onToggleShowSubtitles = { subtitlePreferences.screenshotSubtitles().set(it) },
            cachePath = viewModel.cachePath,
            onSetAsArt = viewModel::setAsArt,
            onShare = { viewModel.shareImage(it, viewModel.pos.value.toInt()) },
            onSave = { viewModel.saveImage(it, viewModel.pos.value.toInt()) },
            takeScreenshot = viewModel::takeScreenshot,
            onDismissScreenshot = {
                viewModel.showSheet(Sheets.None)
                viewModel.unpause()
            },
            onOpenPanel = viewModel::showPanel,
            onDismissRequest = { viewModel.showSheet(Sheets.None) },
            dismissSheet = dismissSheet,
        )
        val panel by viewModel.panelShown.collectAsState()
        PlayerPanels(
            mpv = viewModel.mpv,
            panelShown = panel,
            onDismissRequest = { viewModel.showPanel(Panels.None) },
        )

        val activity = LocalContext.current as PlayerActivity
        val dialog by viewModel.dialogShown.collectAsState()
        val anime by viewModel.currentAnime.collectAsState()
        val playlist by viewModel.currentPlaylist.collectAsState()

        PlayerDialogs(
            dialogShown = dialog,
            episodeDisplayMode = anime?.displayMode,
            episodeList = playlist,
            currentEpisodeIndex = viewModel.getCurrentEpisodeIndex(),
            dateRelativeTime = viewModel.relativeTime,
            dateFormat = viewModel.dateFormat,
            onBookmarkClicked = viewModel::bookmarkEpisode,
            onFillermarkClicked = viewModel::fillermarkEpisode,
            onEpisodeClicked = {
                viewModel.showDialog(Dialogs.None)
                activity.changeEpisode(it)
            },
            onDismissRequest = { viewModel.showDialog(Dialogs.None) },
        )

        BrightnessOverlay(
            brightness = currentBrightness,
        )
    }

    if (showCastSheet) {
        CastSheet(
            castManager = castManager,
            viewModel = viewModel,
            onDismissRequest = { showCastSheet = false },
        )
    }
}

@Composable
private fun PlayerSeekbarWithTimers(
    viewModel: PlayerViewModel,
    playerPreferences: PlayerPreferences,
    gesturePreferences: GesturePreferences,
    isGestureSeeking: Boolean,
    isSeeking: Boolean,
    duration: Float,
    seekBarLiveVideo: Boolean,
    chapters: ImmutableList<Segment>,
) {
    val invertDuration by playerPreferences.invertDuration().collectAsState()
    val readAhead by viewModel.readAhead.collectAsState()
    val preciseSeeking by gesturePreferences.playerSmoothSeek().collectAsState()
    val position by viewModel.pos.collectAsState()
    val seekPosition by viewModel.seekPosition.collectAsState()
    SeekbarWithTimers(
        playerPosition = position,
        seekPosition = seekPosition,
        isGestureSeeking = isGestureSeeking,
        isSeeking = isSeeking,
        duration = duration,
        readAheadValue = readAhead,
        onValueChange = {
            viewModel.updateSeekPos(it)
            viewModel.updateIsSeeking(true)
            if (seekBarLiveVideo) viewModel.previewSeekBar(it)
        },
        onValueChangeFinished = {
            viewModel.seekTo(it.toInt(), preciseSeeking)
            viewModel.updatePlayBackPos(it)
            viewModel.endSeekBarPreview()
            viewModel.updateIsSeeking(false)
        },
        timersInverted = Pair(false, invertDuration),
        durationTimerOnCLick = { playerPreferences.invertDuration().set(!invertDuration) },
        positionTimerOnClick = {},
        chapters = chapters,
    )
}

@Composable
private fun PlayerThumbnailPreview(
    viewModel: PlayerViewModel,
    visible: Boolean,
    image: ImageBitmap?,
    durationS: Long,
    chapters: ImmutableList<Segment>,
    modifier: Modifier = Modifier,
) {
    val seekPosition by viewModel.seekPosition.collectAsState()
    ThumbnailPreview(
        visible = visible,
        image = image,
        positionS = seekPosition.toLong(),
        durationS = durationS,
        chapters = chapters,
        modifier = modifier,
    )
}

fun <T> playerControlsExitAnimationSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) {
        tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
    } else {
        appleSpring(response = 0.32f, damping = 0.90f)
    }

fun <T> playerControlsEnterAnimationSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) {
        tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
    } else {
        appleSpring(response = 0.32f, damping = 0.90f)
    }

private fun playerControlsExitOffsetSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
    if (reduceMotion) {
        tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
    } else {
        appleSpring(
            response = 0.32f,
            damping = 0.90f,
            visibilityThreshold = IntOffset.VisibilityThreshold,
        )
    }

private fun playerControlsEnterOffsetSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
    if (reduceMotion) {
        tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
    } else {
        appleSpring(
            response = 0.32f,
            damping = 0.90f,
            visibilityThreshold = IntOffset.VisibilityThreshold,
        )
    }

private fun formatHoldSpeed(speed: Float): String = "${speed.toFixed(2).toString().removeSuffix(".0")}x"
