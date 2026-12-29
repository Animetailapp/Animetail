package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Gives up a lost cast session after confirming, since its queue goes with it. */
@Composable
internal fun CloseLostCastButton(onClose: () -> Unit, modifier: Modifier = Modifier) {
    var confirming by remember { mutableStateOf(false) }
    IconButton(onClick = { confirming = true }, modifier = modifier) {
        Icon(Icons.Default.Close, contentDescription = stringResource(TLMR.strings.cast_close_lost))
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(TLMR.strings.cast_close_lost_title)) },
            text = { Text(stringResource(TLMR.strings.cast_close_lost_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onClose()
                    },
                ) {
                    Text(stringResource(MR.strings.action_close))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(MR.strings.action_cancel)) }
            },
        )
    }
}
