package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * 1:1 desktop port of Android's `PlaybackSpeedDropdown`.
 */
@Composable
fun PlaybackSpeedDropdown(
    currentSpeed: Double,
    speeds: List<Double>,
    onSelectSpeed: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }) {
            Text("${String.format(Locale.US, "%.2f", currentSpeed).trimEnd('0').trimEnd('.')}x", fontSize = 11.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            speeds.forEach { sp ->
                DropdownMenuItem(
                    text = { Text("${sp}x") },
                    onClick = {
                        expanded = false
                        onSelectSpeed(sp)
                    },
                )
            }
        }
    }
}
