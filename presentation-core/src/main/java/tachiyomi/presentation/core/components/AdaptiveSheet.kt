package tachiyomi.presentation.core.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.apple.AppleGrabberHandle
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.apple.project
import tachiyomi.presentation.core.apple.rubberband
import kotlin.math.roundToInt

@Composable
fun AdaptiveSheet(
    isTabletUi: Boolean,
    enableImplicitDismiss: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dimBackground: Boolean = true,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val reduceMotion = accessibility.reduceMotion
    val haptics = currentAppleHaptics()
    val scrimMultiplierState = animateFloatAsState(
        targetValue = if (dimBackground) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
        } else {
            appleSpring(response = 0.28f, damping = 1.0f)
        },
        label = "adaptiveSheetScrimMultiplier",
    )
    val contrastBorder = if (accessibility.increaseContrast) {
        BorderStroke(1.dp, appleColors.separator)
    } else {
        null
    }

    if (isTabletUi) {
        val alpha = remember { Animatable(0f) }
        val scale = remember { Animatable(if (reduceMotion) 1f else 0.94f) }
        var isDismissing by remember { mutableStateOf(false) }
        val sheetSpring = remember { appleSpring<Float>(response = 0.30f, damping = 0.80f) }
        val internalOnDismissRequest: () -> Unit = {
            if (!isDismissing) {
                isDismissing = true
                haptics.lightImpact()
                scope.launch {
                    coroutineScope {
                        launch {
                            alpha.animateTo(
                                targetValue = 0f,
                                animationSpec = if (reduceMotion) {
                                    tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
                                } else {
                                    sheetSpring
                                },
                            )
                        }
                        if (!reduceMotion) {
                            launch { scale.animateTo(targetValue = 0.94f, animationSpec = sheetSpring) }
                        }
                    }
                    onDismissRequest()
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = 0.36f * alpha.value * scrimMultiplierState.value))
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enableImplicitDismiss,
                    onClick = internalOnDismissRequest,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .requiredWidthIn(max = 460.dp)
                    .graphicsLayer {
                        this.alpha = alpha.value
                        this.scaleX = scale.value
                        this.scaleY = scale.value
                    }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {},
                    )
                    .systemBarsPadding()
                    .imePadding()
                    .padding(vertical = 16.dp)
                    .then(modifier),
                shape = AppleShapes.Dialog,
                color = appleColors.secondaryGroupedBackground,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = contrastBorder,
                content = {
                    BackHandler(
                        enabled = enableImplicitDismiss && !isDismissing,
                        onBack = internalOnDismissRequest,
                    )
                    content()
                },
            )

            LaunchedEffect(Unit) {
                coroutineScope {
                    launch {
                        alpha.animateTo(
                            targetValue = 1f,
                            animationSpec = if (reduceMotion) {
                                tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
                            } else {
                                sheetSpring
                            },
                        )
                    }
                    if (!reduceMotion) {
                        launch { scale.animateTo(targetValue = 1f, animationSpec = sheetSpring) }
                    }
                }
            }
        }
    } else {
        var hasEntered by rememberSaveable { mutableStateOf(false) }
        var hasMeasured by remember { mutableStateOf(false) }
        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        val offsetY = remember { Animatable(0f) }
        val fadeAlpha = remember { Animatable(0f) }
        var isDismissing by remember { mutableStateOf(false) }
        var rawDragY by remember { mutableFloatStateOf(0f) }
        val sheetSpring = remember { appleSpring<Float>(response = 0.30f, damping = 0.80f) }

        val commitDismiss: (Float) -> Unit = { velocity ->
            if (!isDismissing) {
                isDismissing = true
                haptics.lightImpact()
                scope.launch {
                    if (reduceMotion) {
                        fadeAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs),
                        )
                    } else {
                        offsetY.animateTo(
                            targetValue = sheetHeightPx.coerceAtLeast(1f),
                            initialVelocity = velocity,
                            animationSpec = sheetSpring,
                        )
                    }
                    if (isDismissing) {
                        onDismissRequest()
                    }
                }
            }
        }

        val settleSheet: (Float) -> Unit = { velocity ->
            val currentOffset = offsetY.value.coerceAtLeast(0f)
            val projectedOffset = currentOffset + project(velocityPxPerSec = velocity, decelRate = 0.998f)
            val dismissThreshold = minOf(sheetHeightPx * 0.35f, with(density) { 140.dp.toPx() })
            if (enableImplicitDismiss && sheetHeightPx > 0f &&
                (projectedOffset > dismissThreshold || currentOffset > sheetHeightPx * 0.5f)
            ) {
                commitDismiss(velocity)
            } else {
                isDismissing = false
                rawDragY = 0f
                scope.launch {
                    if (reduceMotion) {
                        offsetY.snapTo(0f)
                    } else {
                        offsetY.animateTo(
                            targetValue = 0f,
                            initialVelocity = velocity,
                            animationSpec = sheetSpring,
                        )
                    }
                }
            }
        }

        val nestedScrollConnection = remember(enableImplicitDismiss) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val delta = available.y
                    return if (delta < 0f && source == NestedScrollSource.UserInput && offsetY.value > 0f) {
                        isDismissing = false
                        val current = offsetY.value
                        val next = (current + delta).coerceAtLeast(0f)
                        val consumed = next - current
                        rawDragY = next
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { offsetY.snapTo(next) }
                        Offset(0f, consumed)
                    } else {
                        Offset.Zero
                    }
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    return if (source == NestedScrollSource.UserInput && available.y > 0f) {
                        isDismissing = false
                        val next = offsetY.value.coerceAtLeast(0f) + available.y
                        rawDragY = next
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { offsetY.snapTo(next) }
                        available
                    } else {
                        Offset.Zero
                    }
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val velocityY = available.y
                    return if (velocityY < 0f && offsetY.value > 0f) {
                        settleSheet(velocityY)
                        available
                    } else {
                        Velocity.Zero
                    }
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    return if (offsetY.value > 0f) {
                        settleSheet(available.y)
                        available
                    } else {
                        Velocity.Zero
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val openFraction = when {
                        !hasMeasured -> 0f
                        reduceMotion -> fadeAlpha.value.coerceIn(0f, 1f)
                        sheetHeightPx > 0f -> (1f - (offsetY.value / sheetHeightPx).coerceIn(0f, 1f)) * fadeAlpha.value
                        else -> 0f
                    }
                    drawRect(Color.Black.copy(alpha = 0.36f * openFraction * scrimMultiplierState.value))
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enableImplicitDismiss && !isDismissing && hasMeasured,
                    onClick = { commitDismiss(0f) },
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {},
                    )
                    .then(
                        if (enableImplicitDismiss) {
                            Modifier.nestedScroll(nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    )
                    .then(modifier)
                    .onSizeChanged { size ->
                        if (size.height > 0) {
                            sheetHeightPx = size.height.toFloat()
                            hasMeasured = true
                        }
                    }
                    .offset {
                        IntOffset(
                            x = 0,
                            y = offsetY.value
                                .takeIf { it.isFinite() }
                                ?.roundToInt()
                                ?: 0,
                        )
                    }
                    .graphicsLayer {
                        alpha = if (hasMeasured) fadeAlpha.value else 0f
                    }
                    .draggable(
                        orientation = Orientation.Vertical,
                        enabled = enableImplicitDismiss,
                        state = rememberDraggableState { delta ->
                            isDismissing = false
                            rawDragY += delta
                            val visualOffset = if (rawDragY < 0f) {
                                rubberband(
                                    overshoot = rawDragY,
                                    dimension = sheetHeightPx.coerceAtLeast(300f),
                                    constant = 0.25f,
                                )
                            } else {
                                rawDragY
                            }
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { offsetY.snapTo(visualOffset) }
                        },
                        onDragStarted = {
                            isDismissing = false
                            rawDragY = offsetY.value
                            if (reduceMotion) {
                                scope.launch { fadeAlpha.snapTo(1f) }
                            }
                        },
                        onDragStopped = { velocity ->
                            settleSheet(velocity)
                        },
                    )
                    .statusBarsPadding()
                    .imePadding(),
                shape = AppleShapes.Sheet,
                color = appleColors.secondaryGroupedBackground,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = contrastBorder,
                content = {
                    BackHandler(
                        enabled = enableImplicitDismiss && !isDismissing && hasMeasured,
                        onBack = { commitDismiss(0f) },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppleGrabberHandle()
                        }
                        content()
                    }
                },
            )

            LaunchedEffect(hasMeasured) {
                if (!hasMeasured) return@LaunchedEffect
                if (hasEntered) {
                    offsetY.snapTo(0f)
                    fadeAlpha.snapTo(1f)
                } else if (reduceMotion) {
                    offsetY.snapTo(0f)
                    fadeAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs),
                    )
                    hasEntered = true
                } else {
                    offsetY.snapTo(sheetHeightPx)
                    fadeAlpha.snapTo(1f)
                    offsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = sheetSpring,
                    )
                    hasEntered = true
                }
            }
        }
    }
}
