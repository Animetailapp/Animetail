package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import java.util.Locale
import kotlin.math.abs

/**
 * 1:1 desktop port of Android's `PlaybackSpeedSheet` content.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedSheetContent(
    speed: Double,
    options: List<Double>,
    onSpeedChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "${stringRes("player_sheets_speed_slider_label", "Speed")}: ${String.format(Locale.US, "%.2f", speed)}x",
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
        Slider(
            value = speed.toFloat().coerceIn(0.25f, 3.0f),
            onValueChange = { onSpeedChange(it.toDouble()) },
            valueRange = 0.25f..3.0f,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { sp ->
                FilterChip(
                    selected = abs(speed - sp) < 0.02,
                    onClick = { onSpeedChange(sp) },
                    label = { Text("${sp}x") },
                )
            }
        }
    }
}
