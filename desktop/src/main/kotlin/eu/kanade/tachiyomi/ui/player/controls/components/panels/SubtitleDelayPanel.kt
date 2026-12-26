package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

/**
 * 1:1 desktop port of Android's `SubtitleDelayPanel`.
 */
@Composable
fun SubtitleDelayPanel(
    delayMs: Int,
    onDelayChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "${stringRes("player_sheets_sub_delay_title", "Subtitle delay")}: $delayMs ms",
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onDelayChange(delayMs - 50) }) { Text("-50ms") }
            OutlinedButton(onClick = { onDelayChange(0) }) { Text("0ms") }
            OutlinedButton(onClick = { onDelayChange(delayMs + 50) }) { Text("+50ms") }
        }
    }
}
