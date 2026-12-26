package eu.kanade.presentation.history.components.card

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryProgressState

/**
 * End of an episode row: a button on the newest row, which is the main action; a check once finished and a plain play
 * icon while unfinished on the rest. The whole row resumes, so the icons are only a hint.
 */
@Composable
fun HistoryEpisodeTrailing(
    state: HistoryProgressState,
    isLatest: Boolean,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isLatest -> FilledTonalIconButton(onClick = onResume, modifier = modifier.size(36.dp)) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
        }

        state == HistoryProgressState.Finished -> Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.tertiary,
        )

        else -> Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
