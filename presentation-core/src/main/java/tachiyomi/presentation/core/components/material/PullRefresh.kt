package tachiyomi.presentation.core.components.material

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.AppleGlassTier
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.appleGlass
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.apple.rubberband

/**
 * @param refreshing Whether the layout is currently refreshing
 * @param errorMessage Optional error message shown in place of the spinner
 * @param onRefresh Lambda which is invoked when a swipe to refresh gesture is completed.
 * @param enabled Whether the the layout should react to swipe gestures or not.
 * @param indicatorPadding Content padding for the indicator, to inset the indicator in if required.
 * @param content The content containing a vertically scrollable composable.
 */
@Composable
fun PullRefresh(
    refreshing: Boolean,
    errorMessage: String? = null,
    enabled: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val haptics = currentAppleHaptics()
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val density = LocalDensity.current

    var thresholdHapticFired by remember { mutableStateOf(false) }
    LaunchedEffect(state, refreshing) {
        snapshotFlow { state.distanceFraction }
            .collect { fraction ->
                if (refreshing) return@collect
                if (fraction >= 1f && !thresholdHapticFired) {
                    haptics.gestureThreshold()
                    thresholdHapticFired = true
                } else if (fraction < 0.85f) {
                    thresholdHapticFired = false
                }
            }
    }

    val distanceFraction = state.distanceFraction.coerceAtLeast(0f)
    val isVisible = refreshing || errorMessage != null || distanceFraction > 0.01f
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = AppleMotion.ReducedMotionFadeDurationMs)
        } else {
            AppleMotion.SnappySpring
        },
        label = "pullRefreshAlpha",
    )

    val baseTravelPx = with(density) { 48.dp.toPx() }
    val maxDimensionPx = with(density) { 96.dp.toPx() }
    val targetFraction = if (refreshing) maxOf(distanceFraction, 1f) else distanceFraction
    val rubberbandedOffsetPx = rubberband(
        overshoot = targetFraction * baseTravelPx,
        dimension = maxDimensionPx,
        constant = 0.55f,
    )

    Box(
        modifier = modifier
            .pullToRefresh(
                isRefreshing = refreshing,
                state = state,
                enabled = enabled,
                onRefresh = onRefresh,
            ),
    ) {
        content()

        if (indicatorAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(indicatorPadding)
                    .padding(top = 8.dp)
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        translationY = if (reduceMotion) 0f else rubberbandedOffsetPx
                        val scale = if (reduceMotion || refreshing) {
                            1f
                        } else {
                            0.75f + 0.25f * distanceFraction.coerceIn(0f, 1f)
                        }
                        scaleX = scale
                        scaleY = scale
                    }
            .then(if (errorMessage == null) Modifier.size(40.dp) else Modifier.heightIn(min = 40.dp).widthIn(max = 280.dp).padding(horizontal = 12.dp))
                    .shadow(elevation = 4.dp, shape = AppleShapes.Capsule, clip = false)
                    .appleGlass(
                        tier = AppleGlassTier.Capsule,
                        shape = AppleShapes.Capsule,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (errorMessage == null) {
                    AppleActivitySpinner(
                        modifier = Modifier.size(22.dp),
                        progress = if (refreshing) null else distanceFraction.coerceIn(0f, 1f),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = errorMessage,
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
