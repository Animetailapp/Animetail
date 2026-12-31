package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Those the host kept out, who can't ask again by themselves.
 *
 * @param people their names by the id of their device.
 */
@Composable
internal fun RefusedPeople(people: Map<String, String>, onLetIn: (deviceId: String) -> Unit) {
    PartyCard {
        Text(stringResource(TLMR.strings.watch_party_refused_people), style = MaterialTheme.typography.titleMedium)
        StepText(stringResource(TLMR.strings.watch_party_refused_people_summary))
        people.forEach { (deviceId, name) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
            ) {
                ParticipantAvatar(name)
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = { onLetIn(deviceId) }) {
                    Text(stringResource(TLMR.strings.watch_party_let_in))
                }
            }
        }
    }
}
