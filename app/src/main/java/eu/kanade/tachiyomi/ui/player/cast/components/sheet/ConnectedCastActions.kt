package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CancelPresentation
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * What can be done with the connected device. Sending and picking a quality need the player's
 * video, so they are left out elsewhere.
 */
@Composable
internal fun ConnectedCastActions(
    onOpenControls: () -> Unit,
    onSendVideo: (() -> Unit)?,
    onChooseQuality: (() -> Unit)?,
    onStopCasting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onOpenControls, modifier = Modifier.fillMaxWidth()) {
            ButtonContent(Icons.Default.OpenInFull, stringResource(TLMR.strings.cast_open_controls))
        }
        if (onSendVideo != null || onChooseQuality != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                onSendVideo?.let {
                    FilledTonalButton(onClick = it, modifier = Modifier.weight(1f)) {
                        ButtonContent(
                            Icons.AutoMirrored.Filled.Send,
                            stringResource(TLMR.strings.cast_send_current_video),
                        )
                    }
                }
                onChooseQuality?.let {
                    FilledTonalButton(onClick = it, modifier = Modifier.weight(1f)) {
                        ButtonContent(Icons.Default.HighQuality, stringResource(TLMR.strings.cast_quality))
                    }
                }
            }
        }
        TextButton(
            onClick = onStopCasting,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            ButtonContent(Icons.Default.CancelPresentation, stringResource(TLMR.strings.cast_stop_casting))
        }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Text(text = text, modifier = Modifier.padding(start = 8.dp), maxLines = 1)
}
