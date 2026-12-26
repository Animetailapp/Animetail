package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.player.MpvTrack

/**
 * 1:1 desktop port of Android's `SubtitleTracksSheet` dual-track row (`#1` primary / `#2` secondary).
 */
@Composable
fun SubtitleTrackDualRow(
    track: MpvTrack,
    isSecondary: Boolean,
    onTogglePrimary: () -> Unit,
    onToggleSecondary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            track.displayLabel,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
        )
        FilterChip(
            selected = track.selected,
            onClick = onTogglePrimary,
            label = { Text("#1", fontSize = 11.sp) },
        )
        FilterChip(
            selected = isSecondary,
            onClick = onToggleSecondary,
            label = { Text("#2", fontSize = 11.sp) },
        )
    }
}
