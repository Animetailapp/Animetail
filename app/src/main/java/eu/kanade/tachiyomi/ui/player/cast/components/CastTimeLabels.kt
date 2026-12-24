package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.formatCastTime
import eu.kanade.tachiyomi.ui.player.cast.remainingCastTime
import eu.kanade.tachiyomi.ui.player.cast.totalCastTime
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.toggle
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * The times under the seek bar of the cast controls. Tapping the first one switches between the
 * elapsed and the remaining time, and the second one between the length and the remaining time.
 */
@Composable
internal fun CastTimeLabels(positionSeconds: Double, durationSeconds: Double, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.playerPreferences }
    val startShowsRemaining by preferences.castStartTimeRemaining().collectAsState()
    val endShowsRemaining by preferences.castEndTimeRemaining().collectAsState()
    val remaining = remainingCastTime(positionSeconds, durationSeconds)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TimeLabel(
            text = if (startShowsRemaining) remaining else formatCastTime(positionSeconds),
            onClick = { preferences.castStartTimeRemaining().toggle() },
        )
        TimeLabel(
            text = if (endShowsRemaining) remaining else totalCastTime(durationSeconds),
            onClick = { preferences.castEndTimeRemaining().toggle() },
        )
    }
}

@Composable
private fun TimeLabel(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                onClickLabel = stringResource(TLMR.strings.cast_switch_time),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
    )
}
