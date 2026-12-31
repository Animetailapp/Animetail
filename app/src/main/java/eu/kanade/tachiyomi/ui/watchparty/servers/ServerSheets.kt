package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.ui.watchparty.components.MAX_NAME_LENGTH
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTextField
import eu.kanade.tachiyomi.ui.watchparty.components.PasswordField
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Adds a server of the user, or changes it. The address is covered, as it's all it takes to use it.
 *
 * @param edited null to add another.
 * @param onSave returns false when what was written isn't an address.
 */
@Composable
internal fun OwnServerSheet(
    edited: ServerChoice?,
    onSave: (name: String, address: String) -> Boolean,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(edited?.name.orEmpty()) }
    var address by rememberSaveable { mutableStateOf((edited?.server as? Relay.Own)?.address.orEmpty()) }
    var isInvalid by rememberSaveable { mutableStateOf(false) }
    PartySheet(
        title = stringResource(
            if (edited == null) TLMR.strings.watch_party_server_add else TLMR.strings.watch_party_server_edit,
        ),
        subtitle = stringResource(TLMR.strings.watch_party_server_own_summary),
        onDismissRequest = onDismiss,
    ) {
        PartyTextField(
            value = name,
            label = stringResource(TLMR.strings.watch_party_server_name),
            onChange = { name = it.take(MAX_NAME_LENGTH) },
        )
        PasswordField(
            value = address,
            label = stringResource(TLMR.strings.watch_party_server_address),
            showLabel = stringResource(TLMR.strings.watch_party_server_show_address),
            onChange = {
                address = it
                isInvalid = false
            },
        )
        if (isInvalid) {
            Text(
                text = stringResource(TLMR.strings.watch_party_server_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = { if (onSave(name, address)) onDismiss() else isInvalid = true },
            enabled = address.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(if (edited == null) MR.strings.action_add else MR.strings.action_save)) }
        if (edited != null) {
            TextButton(
                onClick = {
                    onRemove()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(MR.strings.action_delete), color = MaterialTheme.colorScheme.error) }
        }
    }
}
