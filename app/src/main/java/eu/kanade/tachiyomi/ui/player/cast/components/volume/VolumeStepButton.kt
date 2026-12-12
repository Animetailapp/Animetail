package eu.kanade.tachiyomi.ui.player.cast.components.volume

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A round button beside the slider: a tap steps once, holding keeps stepping and speeds up the
 * longer it is held, so both an exact level and a big change are quick.
 */
@Composable
internal fun VolumeStepButton(
    icon: ImageVector,
    description: String,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val currentOnStep = rememberUpdatedState(onStep)
    Surface(
        modifier = modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = description
                onClick {
                    currentOnStep.value()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        currentOnStep.value()
                        val repeat = scope.launch {
                            delay(REPEAT_START_MS)
                            var interval = REPEAT_SLOWEST_MS
                            while (true) {
                                currentOnStep.value()
                                delay(interval)
                                interval = (interval * REPEAT_SPEEDUP).toLong().coerceAtLeast(REPEAT_FASTEST_MS)
                            }
                        }
                        tryAwaitRelease()
                        repeat.cancel()
                    },
                )
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null)
        }
    }
}

private const val REPEAT_START_MS = 400L
private const val REPEAT_SLOWEST_MS = 150L
private const val REPEAT_FASTEST_MS = 40L
private const val REPEAT_SPEEDUP = 0.85
