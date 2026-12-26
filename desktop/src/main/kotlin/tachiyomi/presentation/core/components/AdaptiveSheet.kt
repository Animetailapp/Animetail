package tachiyomi.presentation.core.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AdaptiveSheet(
    isTabletUi: Boolean,
    enableImplicitDismiss: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") swipeDismissThreshold: Dp? = null,
    content: @Composable () -> Unit,
) {
    var targetAlpha by remember { mutableFloatStateOf(0f) }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = sheetAnimationSpec,
        label = "adaptive_sheet_alpha",
    )

    LaunchedEffect(Unit) {
        targetAlpha = 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (enableImplicitDismiss && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    onDismissRequest()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enableImplicitDismiss,
                onClick = onDismissRequest,
            ),
        contentAlignment = if (isTabletUi) Alignment.Center else Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isTabletUi) {
                        Modifier.requiredWidthIn(max = 460.dp).padding(vertical = 16.dp)
                    } else {
                        Modifier.widthIn(max = 460.dp)
                    },
                )
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = {},
                )
                .then(modifier),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            content = content,
        )
    }
}

private val sheetAnimationSpec = tween<Float>(durationMillis = 240)
