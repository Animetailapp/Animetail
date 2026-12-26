package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import kotlin.math.abs

@Composable
fun CastPlaybackOptions(
    speed: Float,
    onSelectSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(CastPlaybackSpeed.SPEEDS) { option ->
            FilterChip(
                selected = abs(speed - option) < 0.01f,
                onClick = { onSelectSpeed(option) },
                label = { Text("${option}x") },
            )
        }
    }
}
