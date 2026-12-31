package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.ui.watchparty.components.KeepItemWhileShown
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** @param onExpel receives whether to keep them out of the next rooms too. */
@Composable
internal fun ExpelDialog(name: String, onDismiss: () -> Unit, onExpel: (isBlocked: Boolean) -> Unit) {
    var isBlocked by remember { mutableStateOf(false) }
    KeepItemWhileShown()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.watch_party_expel_title, name)) },
        text = {
            SwitchRow(
                title = stringResource(TLMR.strings.watch_party_block),
                summary = stringResource(TLMR.strings.watch_party_block_summary),
                isChecked = isBlocked,
                onChange = { isBlocked = it },
            )
        },
        confirmButton = {
            TextButton(onClick = { onExpel(isBlocked) }) { Text(stringResource(TLMR.strings.watch_party_expel)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) } },
    )
}
