package eu.kanade.tachiyomi.ui.watchparty.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.ui.watchparty.servers.displayName
import eu.kanade.tachiyomi.ui.watchparty.servers.help
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Every server the user has, also those that are off, in their order. */
@Composable
internal fun rememberServerChoices(): List<ServerChoice> {
    val context = LocalContext.current
    val saved by remember { context.appGraph.watchPartyPreferences.servers() }.collectAsState()
    return remember(saved) { ServerChoices.parse(saved) }
}

/**
 * The servers of a single room, apart from the ones that are on for all of them.
 *
 * @param used those of the room, see [ServerChoices.forRoom].
 */
@Composable
internal fun RoomServers(
    choices: List<ServerChoice>,
    used: List<PartyServer>,
    hasPassword: Boolean,
    onChange: (serverIds: Set<String>) -> Unit,
) {
    val usedIds = used.map(ServerChoices::idOf).toSet()
    Column(
        modifier = Modifier.padding(vertical = MaterialTheme.padding.small),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Column {
            Text(stringResource(TLMR.strings.watch_party_room_servers), style = MaterialTheme.typography.titleSmall)
            StepText(stringResource(TLMR.strings.watch_party_room_servers_summary))
        }
        choices.forEach { choice ->
            val id = ServerChoices.idOf(choice.server)
            val isAllowed = !hasPassword || choice.server !is PartyServer.Syncplay
            val note = if (isAllowed) choice.server.note else TLMR.strings.watch_party_room_servers_no_password
            ServerCard(
                icon = choice.server.help.icon,
                name = choice.displayName(),
                note = stringResource(note),
                isUsed = id in usedIds,
                isEnabled = isAllowed,
                onChange = { isUsed -> onChange(if (isUsed) usedIds + id else usedIds - id) },
            )
        }
        if (used.isEmpty()) StepText(stringResource(TLMR.strings.watch_party_room_servers_none))
    }
}

/** Lit up while the room uses it, so what is on is seen at a glance. */
@Composable
private fun ServerCard(
    icon: ImageVector,
    name: String,
    note: String,
    isUsed: Boolean,
    isEnabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (isUsed) colors.primaryContainer else colors.surfaceContainerLow)
    val badge by animateColorAsState(if (isUsed) colors.primary else colors.surfaceContainerHighest)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = if (isUsed) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(1.dp, if (isUsed) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth().alpha(if (isEnabled) 1f else DISABLED_ALPHA),
    ) {
        Row(
            modifier = Modifier
                .toggleable(isUsed, enabled = isEnabled, role = Role.Checkbox, onValueChange = onChange)
                .padding(MaterialTheme.padding.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isUsed) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.background(badge, CircleShape).padding(10.dp).size(20.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(note, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                imageVector = if (isUsed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isUsed) colors.primary else colors.outline,
            )
        }
    }
}

private val PartyServer.note: StringResource
    get() = when (this) {
        is Relay.Animetail -> TLMR.strings.watch_party_server_app_note
        is PartyServer.Public -> TLMR.strings.watch_party_server_public_note
        is PartyServer.Syncplay -> TLMR.strings.watch_party_server_syncplay_note
        is Relay.Own -> TLMR.strings.watch_party_server_own_note
    }

private const val DISABLED_ALPHA = .5f
