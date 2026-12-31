package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.ActivityLine
import eu.kanade.tachiyomi.data.watchparty.ChatLine
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.icon
import eu.kanade.tachiyomi.ui.watchparty.components.text
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.text.DateFormat
import java.util.Date

internal fun LazyListScope.feedItems(state: WatchPartyState.InRoom) {
    item(key = "feed-title") {
        Text(
            text = stringResource(TLMR.strings.watch_party_feed),
            style = MaterialTheme.typography.titleSmall,
        )
    }
    if (state.feed.isEmpty()) {
        item(key = "feed-empty") {
            Text(
                text = stringResource(TLMR.strings.watch_party_no_messages),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.medium),
            )
        }
    }
    items(state.feed.size) { index ->
        when (val line = state.feed[index]) {
            is ActivityLine -> ActivityRow(line)

            is ChatLine -> {
                val previous = state.feed.getOrNull(index - 1) as? ChatLine
                ChatBubble(line, isFirstOfAuthor = previous?.participantId != line.participantId)
            }
        }
    }
}

/** Stands out from the rest of what happens, as it's something to take part in. */
@Composable
private fun PollActivity(line: ActivityLine) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(MaterialTheme.padding.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            Icon(line.activity.icon(), contentDescription = null)
            Text(line.activity.text(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ActivityRow(line: ActivityLine) {
    if (line.activity is PartyActivity.StartedPoll || line.activity is PartyActivity.EndedPoll) {
        PollActivity(line)
        return
    }
    val time = remember(line) { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(line.atMillis)) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(line.activity.icon(), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(
            text = line.activity.text(),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            modifier = Modifier.weight(1f),
        )
        Text(time, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun ChatBubble(line: ChatLine, isFirstOfAuthor: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            MaterialTheme.padding.small,
            if (line.isOwn) Alignment.End else Alignment.Start,
        ),
    ) {
        if (!line.isOwn) {
            Box(Modifier.size(32.dp)) { if (isFirstOfAuthor) ParticipantAvatar(line.participantName, size = 32.dp) }
        }
        Surface(
            color = if (line.isOwn) colors.primaryContainer else colors.surfaceContainerHigh,
            shape = if (line.isOwn) OWN_BUBBLE else OTHERS_BUBBLE,
            modifier = Modifier.weight(1f, fill = false).widthIn(max = 420.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                if (!line.isOwn && isFirstOfAuthor) {
                    Text(
                        text = line.participantName,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                }
                Text(line.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val OWN_BUBBLE = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
private val OTHERS_BUBBLE = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
