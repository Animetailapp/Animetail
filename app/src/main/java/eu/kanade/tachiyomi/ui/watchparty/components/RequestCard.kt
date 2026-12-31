package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.PartyRequest
import eu.kanade.tachiyomi.data.watchparty.RequestKind
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Someone waiting for the answer of this user. */
@Composable
internal fun RequestCard(request: PartyRequest, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    val wish = when (request.kind) {
        RequestKind.Join -> TLMR.strings.watch_party_request_join
        RequestKind.Video -> TLMR.strings.watch_party_request_video
        RequestKind.Friend -> TLMR.strings.watch_party_request_friend
    }
    AnswerCard(
        name = request.name,
        wish = stringResource(wish),
        accept = stringResource(TLMR.strings.watch_party_accept),
        refuse = stringResource(TLMR.strings.watch_party_refuse),
        onAnswer = { manager.answer(request, accept = it) },
        modifier = modifier,
    )
}

/** What somebody wants. The answers go below when there is no room for them on the side. */
@Composable
internal fun AnswerCard(
    name: String,
    wish: String,
    accept: String,
    refuse: String,
    onAnswer: (accept: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CardShape,
        shadowElevation = 2.dp,
    ) {
        BoxWithConstraints(Modifier.padding(MaterialTheme.padding.medium)) {
            if (maxWidth >= SINGLE_ROW_WIDTH) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                ) {
                    Requester(name, wish, Modifier.weight(1f))
                    Answers(accept, refuse, onAnswer)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
                    Requester(name, wish, Modifier.fillMaxWidth())
                    Answers(accept, refuse, onAnswer, Modifier.fillMaxWidth(), isStretched = true)
                }
            }
        }
    }
}

@Composable
private fun Requester(name: String, wish: String, modifier: Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        ParticipantAvatar(name, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = wish,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Answers(
    accept: String,
    refuse: String,
    onAnswer: (accept: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isStretched: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        val buttonModifier = if (isStretched) Modifier.weight(1f) else Modifier
        FilledTonalButton(onClick = { onAnswer(false) }, modifier = buttonModifier) {
            Text(refuse, maxLines = 1)
        }
        Button(onClick = { onAnswer(true) }, modifier = buttonModifier) {
            Icon(Icons.Outlined.Check, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(MaterialTheme.padding.small))
            Text(accept, maxLines = 1)
        }
    }
}

private val SINGLE_ROW_WIDTH = 420.dp
