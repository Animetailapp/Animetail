package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** How the others see this user, who can change it. */
@Composable
internal fun UserName(name: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    UserNameRow(name, onEdit = { isEditing = true }, modifier)
    if (isEditing) {
        UserNameSheet(
            name = name,
            onDismiss = { isEditing = false },
            onSave = {
                isEditing = false
                onChange(it)
            },
        )
    }
}

@Composable
private fun UserNameRow(userName: String, onEdit: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier.clickable(onClick = onEdit).padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        ParticipantAvatar(userName)
        Column(Modifier.weight(1f)) {
            Text(
                text = userName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(TLMR.strings.watch_party_your_name_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Outlined.Edit, contentDescription = stringResource(TLMR.strings.watch_party_your_name))
    }
}

@Composable
internal fun UserNameSheet(name: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_your_name),
        subtitle = stringResource(TLMR.strings.watch_party_your_name_summary),
        onDismissRequest = onDismiss,
    ) {
        PartyTextField(text, stringResource(TLMR.strings.watch_party_your_name), { text = it.take(MAX_NAME_LENGTH) })
        Button(
            onClick = { onSave(text.trim()) },
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(MR.strings.action_save)) }
    }
}
