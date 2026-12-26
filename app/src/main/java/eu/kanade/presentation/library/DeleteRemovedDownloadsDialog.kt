package eu.kanade.presentation.library

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Asked when entries with downloads are removed without the usual confirmation.
 *
 * @param onDismissRequest closes the dialog; on its own it leaves the entries in the library.
 * @param onConfirm removes the entries, along with their downloads when its argument is true.
 */
@Composable
fun DeleteRemovedDownloadsDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (deleteDownloads: Boolean) -> Unit,
) {
    fun confirm(deleteDownloads: Boolean) {
        onDismissRequest()
        onConfirm(deleteDownloads)
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(TLMR.strings.delete_removed_downloads_title)) },
        text = { Text(text = stringResource(TLMR.strings.delete_removed_downloads_message)) },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { confirm(deleteDownloads = false) }) {
                    Text(text = stringResource(TLMR.strings.delete_removed_downloads_keep))
                }
                TextButton(onClick = { confirm(deleteDownloads = true) }) {
                    Text(text = stringResource(MR.strings.action_delete))
                }
            }
        },
    )
}
