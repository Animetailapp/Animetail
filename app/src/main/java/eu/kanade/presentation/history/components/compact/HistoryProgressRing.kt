package eu.kanade.presentation.history.components.compact

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryProgressState
import eu.kanade.domain.history.progressFraction

/** Play icon inside a ring that fills with what has been watched, or a check once it is finished. */
@Composable
internal fun HistoryProgressRing(state: HistoryProgressState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isFinished = state == HistoryProgressState.Finished
    Box(modifier = modifier.size(32.dp), contentAlignment = Alignment.Center) {
        state.progressFraction()?.let { fraction ->
            CircularProgressIndicator(
                progress = { fraction },
                modifier = Modifier.matchParentSize(),
                color = colors.primary,
                trackColor = colors.surfaceContainerHighest,
                strokeWidth = 2.5.dp,
                gapSize = 0.dp,
            )
        }
        Icon(
            imageVector = if (isFinished) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isFinished) colors.tertiary else colors.primary,
        )
    }
}
