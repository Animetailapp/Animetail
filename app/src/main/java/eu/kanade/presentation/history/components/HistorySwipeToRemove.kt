package eu.kanade.presentation.history.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.swipeRemoves
import eu.kanade.presentation.history.LocalHistoryRowSwipe
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/**
 * Dragging the row from its end past [swipeRemoves]' distance and letting go removes it; anywhere before that it goes
 * back. Material's swipe box isn't used because it dismisses after a few dp or with a flick, which removed rows by
 * accident. The row is only hidden by the caller, so undoing brings it back.
 */
@Composable
fun HistorySwipeToRemove(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var dragged by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var rowWidth by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val removes by remember { derivedStateOf { swipeRemoves(dragged, rowWidth) } }

    val reportSwiping by rememberUpdatedState(LocalHistoryRowSwipe.current)
    // Cleared on dispose too, so a row that leaves the list mid-swipe can't leave the pager locked.
    DisposableEffect(Unit) {
        onDispose { reportSwiping(false) }
    }
    LaunchedEffect(dragging) { reportSwiping(dragging) }
    LaunchedEffect(removes) {
        if (removes && dragging) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }

    Box(modifier = modifier.onSizeChanged { rowWidth = it.width }) {
        if (dragged > 0f) {
            RemoveBackground(removes = removes, shape = shape, modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(-dragged.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    reverseDirection = LocalLayoutDirection.current == LayoutDirection.Ltr,
                    state = rememberDraggableState { delta ->
                        dragged = (dragged + delta).coerceIn(0f, rowWidth.toFloat())
                    },
                    onDragStarted = {
                        settling?.cancel()
                        dragging = true
                    },
                    onDragStopped = {
                        dragging = false
                        val removing = swipeRemoves(dragged, rowWidth)
                        settling = scope.launch {
                            animate(dragged, if (removing) rowWidth.toFloat() else 0f) { value, _ -> dragged = value }
                            if (removing) onRemove()
                        }
                    },
                ),
        ) {
            content()
        }
    }
}

/** What the row uncovers: muted until letting go would remove it. */
@Composable
private fun RemoveBackground(removes: Boolean, shape: Shape, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (removes) colors.errorContainer else colors.surfaceContainerHighest,
        label = "removeBackground",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .padding(horizontal = MaterialTheme.padding.large),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = stringResource(MR.strings.history_remove_entry),
            tint = if (removes) colors.onErrorContainer else colors.onSurfaceVariant,
        )
    }
}
