package eu.kanade.presentation.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A snackbar that is dismissed by swiping it to either side or down. */
@Composable
fun SwipeableSnackbar(data: SnackbarData, modifier: Modifier = Modifier) = key(data) {
    val swipeState = rememberSwipeToDismissBoxState()
    var downOffset by remember { mutableFloatStateOf(0f) }
    val dismissDistance = with(LocalDensity.current) { 48.dp.toPx() }
    SwipeToDismissBox(
        state = swipeState,
        backgroundContent = {},
        modifier = modifier
            .offset { IntOffset(0, downOffset.roundToInt()) }
            .draggable(
                state = rememberDraggableState { delta -> downOffset = (downOffset + delta).coerceAtLeast(0f) },
                orientation = Orientation.Vertical,
                onDragStopped = {
                    if (downOffset > dismissDistance) data.dismiss() else downOffset = 0f
                },
            ),
        onDismiss = { data.dismiss() },
    ) {
        Snackbar(data)
    }
}
