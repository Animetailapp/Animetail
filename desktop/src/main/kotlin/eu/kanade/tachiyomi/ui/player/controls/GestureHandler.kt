package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 1:1 desktop port of Android's `GestureHandler`.
 */
@Composable
fun GestureHandler(
    onSingleTap: () -> Unit,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapCenter: () -> Unit,
    onDoubleTapRight: () -> Unit,
    onHorizontalSwipe: (deltaPx: Float) -> Unit = {},
    onHorizontalSwipeEnd: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        when {
                            offset.x < width * 0.35f -> onDoubleTapLeft()
                            offset.x > width * 0.65f -> onDoubleTapRight()
                            else -> onDoubleTapCenter()
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onDragEnd = {
                        cumulativeDrag = 0f
                        onHorizontalSwipeEnd()
                    },
                    onDragCancel = {
                        cumulativeDrag = 0f
                        onHorizontalSwipeEnd()
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                        onHorizontalSwipe(cumulativeDrag)
                    },
                )
            },
        content = content,
    )
}
