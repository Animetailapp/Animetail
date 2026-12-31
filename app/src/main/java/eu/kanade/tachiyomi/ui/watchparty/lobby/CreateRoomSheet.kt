package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.room.RoomOptions
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.MAX_NAME_LENGTH
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTextField
import eu.kanade.tachiyomi.ui.watchparty.components.PasswordField
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimePickerSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimeRow
import eu.kanade.tachiyomi.ui.watchparty.picker.EpisodeChoiceSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.VideoChoice
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.ui.watchparty.servers.displayName
import eu.kanade.tachiyomi.ui.watchparty.settings.EntryRules
import eu.kanade.tachiyomi.ui.watchparty.settings.GuestRules
import eu.kanade.tachiyomi.ui.watchparty.settings.RoomReach
import eu.kanade.tachiyomi.ui.watchparty.settings.RoomServers
import eu.kanade.tachiyomi.ui.watchparty.settings.rememberServerChoices
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * @param serverIds those only this room uses, null for the ones that are on.
 * @param start what the room begins with, null to choose it inside.
 */
internal class NewRoom(
    val name: String,
    val password: String,
    val options: RoomOptions,
    val serverIds: Set<String>?,
    val start: VideoChoice?,
)

/**
 * Starts as the last room did, so a single tap creates it.
 *
 * @param guestName the friend who is invited once it opens, if any.
 */
@Composable
internal fun CreateRoomSheet(
    userName: String,
    guestName: String?,
    onDismiss: () -> Unit,
    onCreate: (NewRoom) -> Unit,
) {
    val context = LocalContext.current
    val defaultName = stringResource(TLMR.strings.watch_party_default_room_name, userName).take(MAX_NAME_LENGTH)
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var password by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(context.appGraph.watchPartyPreferences.roomOptions().get()) }
    var serverIds by remember { mutableStateOf<Set<String>?>(null) }
    var start by remember { mutableStateOf<StartingVideo?>(null) }
    val choices = rememberServerChoices()
    val hasPassword = password.isNotEmpty()
    val servers = ServerChoices.forRoom(choices, serverIds, hasPassword)

    PartySheet(
        title = stringResource(TLMR.strings.watch_party_create),
        subtitle = guestName?.let { stringResource(TLMR.strings.watch_party_create_with, it) }
            ?: stringResource(TLMR.strings.watch_party_create_help),
        onDismissRequest = onDismiss,
    ) {
        PartyTextField(
            value = name,
            label = stringResource(TLMR.strings.watch_party_room_name),
            onChange = { name = it.take(MAX_NAME_LENGTH) },
        )
        StartingVideoRow(start, onChange = { start = it })
        Section(
            title = TLMR.strings.watch_party_section_reach,
            summary = options.reachText(choices.filter { it.server in servers }),
            icon = Icons.Outlined.Public,
        ) {
            RoomReach(options, onChange = { options = it }) {
                RoomServers(choices, servers, hasPassword, onChange = { serverIds = it })
            }
        }
        Section(
            title = TLMR.strings.watch_party_section_entry,
            summary = stringResource(TLMR.strings.watch_party_section_entry_summary),
            icon = Icons.Outlined.Lock,
        ) {
            PasswordField(
                value = password,
                label = stringResource(TLMR.strings.watch_party_password_optional),
                onChange = { password = it },
            )
            EntryRules(options.settings, onChange = { options = options.copy(settings = it) })
        }
        Section(
            title = TLMR.strings.watch_party_section_guests,
            summary = stringResource(TLMR.strings.watch_party_section_guests_summary),
            icon = Icons.Outlined.Group,
        ) { GuestRules(options.settings, onChange = { options = options.copy(settings = it) }) }
        Button(
            onClick = { onCreate(NewRoom(name.trim(), password, options, serverIds, start?.choice)) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(TLMR.strings.watch_party_create)) }
    }
}

@Composable
private fun Section(
    title: StringResource,
    summary: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) = CollapsibleSection(
    title = stringResource(title),
    summary = summary,
    icon = icon,
    color = MaterialTheme.colorScheme.surface,
    content = content,
)

@Composable
private fun RoomOptions.reachText(servers: List<ServerChoice>): String {
    val reach = stringResource(
        when {
            invitesOnline && isListed -> TLMR.strings.watch_party_reach_everyone
            invitesOnline -> TLMR.strings.watch_party_reach_online
            else -> TLMR.strings.watch_party_reach_network
        },
    )
    if (!invitesOnline || servers.isEmpty()) return reach
    val names = servers.map { it.displayName() }.joinToString()
    return "$reach\n$names"
}

private class StartingVideo(val anime: PartyAnime, val choice: VideoChoice)

/** What the room begins with. It can also be chosen once inside. */
@Composable
private fun StartingVideoRow(start: StartingVideo?, onChange: (StartingVideo?) -> Unit) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf<PartyAnime?>(null) }
    PartyCard(color = MaterialTheme.colorScheme.surface) {
        if (start == null) {
            ActionRow(
                icon = Icons.Outlined.Movie,
                title = stringResource(TLMR.strings.watch_party_choose_start),
                summary = stringResource(TLMR.strings.watch_party_choose_start_summary),
                onClick = { isPicking = true },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val isOnlyTitle = start.choice is VideoChoice.OnlyTitle
                AnimeRow(
                    anime = if (isOnlyTitle) start.anime.copy(nextEpisode = null) else start.anime,
                    onClick = { isPicking = true },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onChange(null) }) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_remove))
                }
            }
            if (start.choice is VideoChoice.OnlyTitle) {
                StepText(stringResource(TLMR.strings.watch_party_episode_pending))
            }
        }
    }
    val anime = picked
    when {
        anime != null -> EpisodeChoiceSheet(
            anime = anime,
            onDismiss = { picked = null },
            onChoose = {
                picked = null
                isPicking = false
                onChange(StartingVideo(anime, it))
            },
        )

        isPicking -> AnimePickerSheet(
            title = stringResource(TLMR.strings.watch_party_choose_start),
            onDismiss = { isPicking = false },
            onPick = { picked = it },
        )
    }
}
