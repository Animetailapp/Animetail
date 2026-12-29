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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.player.components.LeftSideOvalShape
import eu.kanade.presentation.player.components.RightSideOvalShape
import eu.kanade.presentation.theme.playerRippleConfiguration
import eu.kanade.tachiyomi.ui.player.HorizontalSwipeGesture
import eu.kanade.tachiyomi.ui.player.LongPressGesture
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.PlayerUpdates
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.DoubleTapSeekTriangles
import `is`.xyz.mpv.MPV
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.appleSmokedGlass
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.util.collectAsState
import kotlin.math.roundToInt

private const val CONTROLS_FADE_RESET_DELAY_MS = 400L

@Composable
fun GestureHandler(
    viewModel: PlayerViewModel,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    onControlsFadeOnlyChange: (Boolean) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val playerPreferences = remember { appGraph.playerPreferences }
    val gesturePreferences = remember { appGraph.gesturePreferences }
    val audioPreferences = remember { appGraph.audioPreferences }

    val panelShown by viewModel.panelShown.collectAsState()
    val allowGesturesInPanels by playerPreferences.allowGestures().collectAsState()
    val duration by viewModel.duration.collectAsState()
    val controlsShown by viewModel.controlsShown.collectAsState()
    val areControlsLocked by viewModel.areControlsLocked.collectAsState()
    val seekAmount by viewModel.doubleTapSeekAmount.collectAsState()
    val isSeekingForwards by viewModel.isSeekingForwards.collectAsState()
    var isDoubleTapSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(seekAmount) {
        delay(800)
        isDoubleTapSeeking = false
        viewModel.updateSeekAmount(0)
        viewModel.updateSeekText(null)
        delay(100)
        viewModel.hideSeekBar()
    }

    val gestureVolumeBrightness = gesturePreferences.gestureVolumeBrightness().get()
    val swapVolumeBrightness by gesturePreferences.swapVolumeBrightness().collectAsState()
    val horizontalSwipeGesture by gesturePreferences.horizontalSwipeGesture().collectAsState()
    val preciseSeeking by gesturePreferences.playerSmoothSeek().collectAsState()
    val swipeSeekLiveVideo by gesturePreferences.swipeSeekLiveVideo().collectAsState()
    val showSeekbar by gesturePreferences.showSeekBar().collectAsState()
    val longPressGesture by gesturePreferences.longPressGesture().collectAsState()
    val pinchToZoom by gesturePreferences.pinchToZoom().collectAsState()
    var controlsHiddenByHold by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentVolume by viewModel.currentVolume.collectAsState()
    val currentMPVVolume by viewModel.currentMPVVolume.collectAsState()
    val currentBrightness by viewModel.currentBrightness.collectAsState()
    val volumeBoostingCap = audioPreferences.volumeBoostCap().get()
    val haptics = LocalHapticFeedback.current
    val appleHaptics = currentAppleHaptics()

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeGestures)
            .pointerInput(horizontalSwipeGesture) {
                // A speed swipe can follow the hold and sets the speed that is kept afterwards.
                if (horizontalSwipeGesture == HorizontalSwipeGesture.Speed) return@pointerInput
                // The finger moves a little while it holds the speed, which would start another swipe.
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (viewModel.isHoldingSpeed) {
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (controlsShown) viewModel.hideControls() else viewModel.showControls()
                    },
                    onDoubleTap = {
                        if (areControlsLocked || isDoubleTapSeeking) return@detectTapGestures
                        if (it.x > size.width * 3 / 5) {
                            if (!isSeekingForwards) viewModel.updateSeekAmount(0)
                            viewModel.handleRightDoubleTap()
                            isDoubleTapSeeking = true
                        } else if (it.x < size.width * 2 / 5) {
                            if (isSeekingForwards) viewModel.updateSeekAmount(0)
                            viewModel.handleLeftDoubleTap()
                            isDoubleTapSeeking = true
                        } else {
                            viewModel.handleCenterDoubleTap()
                        }
                    },
                    onPress = {
                        if (panelShown != Panels.None && !allowGesturesInPanels) {
                            viewModel.panelShown.update { Panels.None }
                        }
                        val press = PressInteraction.Press(
                            it.copy(x = if (it.x > size.width * 3 / 5) it.x - size.width * 0.6f else it.x),
                        )
                        if (!areControlsLocked && isDoubleTapSeeking && seekAmount != 0) {
                            if (it.x > size.width * 3 / 5) {
                                if (!isSeekingForwards) viewModel.updateSeekAmount(0)
                                viewModel.handleRightDoubleTap()
                            } else if (it.x < size.width * 2 / 5) {
                                if (isSeekingForwards) viewModel.updateSeekAmount(0)
                                viewModel.handleLeftDoubleTap()
                            } else {
                                viewModel.handleCenterDoubleTap()
                            }
                        } else {
                            isDoubleTapSeeking = false
                        }
                        interactionSource.emit(press)
                        tryAwaitRelease()
                        viewModel.endSpeedHold()
                        if (controlsHiddenByHold) {
                            controlsHiddenByHold = false
                            viewModel.showControls()
                            // Keep fade-only until the fade in has finished, otherwise the panels slide in.
                            scope.launch {
                                delay(CONTROLS_FADE_RESET_DELAY_MS)
                                onControlsFadeOnlyChange(false)
                            }
                        }
                        interactionSource.emit(PressInteraction.Release(press))
                    },
                    onLongPress = {
                        if (areControlsLocked) return@detectTapGestures
                        if (longPressGesture == LongPressGesture.Off) return@detectTapGestures
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        // A paused video has no speed to change.
                        if (longPressGesture == LongPressGesture.Speed && !viewModel.paused.value) {
                            viewModel.startSpeedHold()
                            if (controlsShown) {
                                controlsHiddenByHold = true
                                onControlsFadeOnlyChange(true)
                                viewModel.hideControls()
                            }
                        } else {
                            viewModel.pause()
                            viewModel.sheetShown.update { Sheets.Screenshot }
                        }
                    },
                )
            }
            .pointerInput(areControlsLocked, horizontalSwipeGesture) {
                if (horizontalSwipeGesture != HorizontalSwipeGesture.Seek || areControlsLocked) return@pointerInput
                var startingPosition = viewModel.pos.value.toInt()
                var startingX = 0f
                var wasPlayerAlreadyPause = false
                var lastLiveSeekAt = 0L
                val finishSeek = {
                    viewModel.finishSwipeSeek(duration, preciseSeeking)
                    viewModel.updateIsSeeking(false)
                    viewModel.hideSeekBar()
                    if (!wasPlayerAlreadyPause) viewModel.unpause()
                }
                detectHorizontalDragGestures(
                    onDragStart = {
                        startingPosition = viewModel.pos.value.toInt()
                        startingX = it.x
                        wasPlayerAlreadyPause = viewModel.paused.value
                        viewModel.updateSeekPos(viewModel.pos.value)
                        viewModel.updateIsSeeking(true)
                        if (swipeSeekLiveVideo) viewModel.pause()
                    },
                    onDragEnd = finishSeek,
                    onDragCancel = finishSeek,
                ) { change, dragAmount ->
                    if (viewModel.pos.value <= 0f && dragAmount < 0) return@detectHorizontalDragGestures
                    if (viewModel.pos.value >= duration && dragAmount > 0) {
                        return@detectHorizontalDragGestures
                    }
                    calculateNewHorizontalGestureValue(startingPosition, startingX, change.position.x, 0.15f).let {
                        viewModel.gestureSeekAmount.update { _ ->
                            Pair(
                                startingPosition,
                                (it - startingPosition)
                                    .coerceIn(0 - startingPosition, (duration - startingPosition).toInt()),
                            )
                        }
                        viewModel.updateSeekPos(it.toFloat().coerceIn(0f, duration))
                        if (swipeSeekLiveVideo && change.uptimeMillis - lastLiveSeekAt >= LIVE_SEEK_INTERVAL_MS) {
                            lastLiveSeekAt = change.uptimeMillis
                            viewModel.previewSeek(it)
                        }
                    }

                    if (showSeekbar) viewModel.showSeekBar()
                }
            }
            .pointerInput(areControlsLocked, horizontalSwipeGesture) {
                if (horizontalSwipeGesture != HorizontalSwipeGesture.Speed || areControlsLocked) return@pointerInput
                var startingSpeed = viewModel.playbackSpeed.value
                var swipeSpeed = startingSpeed
                var startingX = 0f
                var stepWidthPx = 1f
                // Applied live while swiping and kept afterwards, saved like a speed picked on the speed button.
                val saveSwipeSpeed = {
                    if (swipeSpeed != startingSpeed) playerPreferences.playerSpeed().set(swipeSpeed)
                }
                detectHorizontalDragGestures(
                    onDragStart = {
                        startingSpeed = viewModel.playbackSpeed.value
                        swipeSpeed = startingSpeed
                        startingX = it.x
                        stepWidthPx = size.width.toFloat() / SPEED_SWIPE_STEPS_PER_WIDTH
                        viewModel.displaySpeedSlider()
                    },
                    onDragEnd = saveSwipeSpeed,
                    onDragCancel = saveSwipeSpeed,
                ) { change, _ ->
                    val speed = speedForSwipe(startingSpeed, change.position.x - startingX, stepWidthPx)
                    if (speed != swipeSpeed) {
                        swipeSpeed = speed
                        viewModel.swipeSpeedTo(speed)
                        appleHaptics.segmentTick()
                    }
                    viewModel.displaySpeedSlider()
                }
            }
            .pointerInput(areControlsLocked) {
                if (!gestureVolumeBrightness || areControlsLocked) return@pointerInput
                var startingY = 0f
                var mpvVolumeStartingY = 0f
                var originalVolume = currentVolume
                var originalMPVVolume = currentMPVVolume
                var originalBrightness = currentBrightness
                val brightnessGestureSens = 0.001f
                val volumeGestureSens = 0.001f * viewModel.maxVolume
                val mpvVolumeGestureSens = 0.001f * volumeBoostingCap
                val isIncreasingVolumeBoost: (Float) -> Boolean = {
                    volumeBoostingCap > 0 &&
                        currentVolume == viewModel.maxVolume &&
                        currentMPVVolume - 100 < volumeBoostingCap &&
                        it < 0
                }
                val isDecreasingVolumeBoost: (Float) -> Boolean = {
                    volumeBoostingCap > 0 &&
                        currentVolume == viewModel.maxVolume &&
                        currentMPVVolume - 100 in 1..volumeBoostingCap &&
                        it > 0
                }
                detectVerticalDragGestures(
                    onDragEnd = { startingY = 0f },
                    onDragStart = {
                        startingY = 0f
                        mpvVolumeStartingY = 0f
                        originalVolume = currentVolume
                        originalMPVVolume = currentMPVVolume
                        originalBrightness = currentBrightness
                    },
                ) { change, amount ->
                    if (viewModel.isHoldingSpeed) return@detectVerticalDragGestures
                    val changeVolume: () -> Unit = {
                        if (isIncreasingVolumeBoost(amount) || isDecreasingVolumeBoost(amount)) {
                            if (mpvVolumeStartingY == 0f) {
                                startingY = 0f
                                originalVolume = currentVolume
                                mpvVolumeStartingY = change.position.y
                            }
                            viewModel.changeMPVVolumeTo(
                                calculateNewVerticalGestureValue(
                                    originalMPVVolume,
                                    mpvVolumeStartingY,
                                    change.position.y,
                                    mpvVolumeGestureSens,
                                )
                                    .coerceIn(100..volumeBoostingCap + 100),
                            )
                        } else {
                            if (startingY == 0f) {
                                mpvVolumeStartingY = 0f
                                originalMPVVolume = currentMPVVolume
                                startingY = change.position.y
                            }
                            viewModel.changeVolumeTo(
                                calculateNewVerticalGestureValue(
                                    originalVolume,
                                    startingY,
                                    change.position.y,
                                    volumeGestureSens,
                                ),
                            )
                        }
                        viewModel.displayVolumeSlider()
                    }
                    val changeBrightness: () -> Unit = {
                        if (startingY == 0f) startingY = change.position.y
                        viewModel.changeBrightnessTo(
                            calculateNewVerticalGestureValue(
                                originalBrightness,
                                startingY,
                                change.position.y,
                                brightnessGestureSens,
                            ),
                        )
                        viewModel.displayBrightnessSlider()
                    }
                    if (swapVolumeBrightness) {
                        if (change.position.x > size.width / 2) changeBrightness() else changeVolume()
                    } else {
                        if (change.position.x < size.width / 2) changeBrightness() else changeVolume()
                    }
                }
            }
            .pointerInput(areControlsLocked, pinchToZoom) {
                if (!pinchToZoom || areControlsLocked) return@pointerInput
                detectPinchGestures(onStart = viewModel.videoZoom::start) { zoomChange, pan, focus ->
                    val scale = viewModel.videoZoom.transform(zoomChange, pan, focus)
                    viewModel.playerUpdate.update { PlayerUpdates.ShowText("${(scale * 100).roundToInt()}%") }
                }
            },
    )
}

@Composable
fun DoubleTapToSeekOvals(
    amount: Int,
    text: String?,
    showOvals: Boolean,
    showSeekIcon: Boolean,
    showSeekTime: Boolean,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val alphaState = animateFloatAsState(
        targetValue = if (amount == 0) 0f else 0.18f,
        animationSpec = if (reduceMotion) {
            tween(AppleMotion.ReducedMotionFadeDurationMs)
        } else {
            appleSpring(response = 0.25f, damping = 1.0f)
        },
        label = "double_tap_animation_alpha",
    )
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = if (amount > 0) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides playerRippleConfiguration,
        ) {
            if (amount != 0 || text != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.4f), // 2 fifths
                    contentAlignment = Alignment.Center,
                ) {
                    if (showOvals) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(if (amount > 0) RightSideOvalShape else LeftSideOvalShape)
                                .drawBehind {
                                    drawRect(color = Color.White.copy(alpha = alphaState.value))
                                }
                                .indication(interactionSource, ripple()),
                        )
                    }
                    if (showSeekIcon || showSeekTime) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .appleSmokedGlass(shape = AppleShapes.Large, alpha = 0.72f)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            if (showSeekIcon) {
                                DoubleTapSeekTriangles(isForward = amount > 0)
                            }
                            if (showSeekTime) {
                                Text(
                                    text = text ?: pluralStringResource(AYMR.plurals.seconds, amount, amount),
                                    style = AppleTypography.subheadline.tabular().copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun calculateNewVerticalGestureValue(originalValue: Int, startingY: Float, newY: Float, sensitivity: Float): Int {
    return originalValue + ((startingY - newY) * sensitivity).toInt()
}

fun calculateNewVerticalGestureValue(originalValue: Float, startingY: Float, newY: Float, sensitivity: Float): Float {
    return originalValue + ((startingY - newY) * sensitivity)
}

fun calculateNewHorizontalGestureValue(originalValue: Int, startingX: Float, newX: Float, sensitivity: Float): Int {
    return originalValue + ((newX - startingX) * sensitivity).toInt()
}

fun calculateNewHorizontalGestureValue(originalValue: Float, startingX: Float, newX: Float, sensitivity: Float): Float {
    return originalValue + ((newX - startingX) * sensitivity)
}

/** Wait between seeks of the video itself while the finger moves, so slow streams can keep up. */
internal const val LIVE_SEEK_INTERVAL_MS = 150L

/** Goes to the position the swipe ended at, which doesn't count as watched. */
internal fun PlayerViewModel.finishSwipeSeek(duration: Float, precise: Boolean) {
    val target = seekPosition.value
    // Seek first: the new position only counts as asked for once the seek was requested.
    seekTo(target.coerceIn(0f, duration).toInt(), precise)
    updatePlayBackPos(target)
    // Cleared last: without it updatePlayBackPos takes the new position as watched.
    gestureSeekAmount.update { null }
}
