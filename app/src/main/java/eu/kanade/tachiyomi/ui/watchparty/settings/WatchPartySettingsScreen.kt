package eu.kanade.tachiyomi.ui.watchparty.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.room.BlockedPerson
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.UserName
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.ui.watchparty.servers.displayName
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WatchPartyServersRoute
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus

/** Everything of the watch party that can be chosen beforehand. Each change is saved right away. */
@Composable
fun WatchPartySettingsScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val manager = context.appGraph.watchPartyManager
    val preferences = remember { context.appGraph.watchPartyPreferences }
    var userName by remember { mutableStateOf(manager.userName()) }
    val roomOptions = remember { preferences.roomOptions() }
    val options by roomOptions.collectAsState()
    Scaffold(
        topBar = { behavior ->
            AppBar(
                title = stringResource(TLMR.strings.watch_party_all_settings),
                navigateUp = navigator::pop,
                scrollBehavior = behavior,
            )
        },
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val width = Modifier.widthIn(max = MAX_WIDTH)
            item { StepText(stringResource(TLMR.strings.watch_party_settings_help), width.fillMaxWidth()) }
            item {
                PartyCard(width) {
                    UserName(
                        name = userName,
                        onChange = {
                            manager.changeUserName(it)
                            userName = manager.userName()
                        },
                    )
                }
            }
            item {
                CollapsibleSection(
                    title = stringResource(TLMR.strings.watch_party_section_playback),
                    summary = stringResource(TLMR.strings.watch_party_section_playback_summary),
                    icon = Icons.Outlined.Sync,
                    modifier = width,
                    startsExpanded = true,
                ) { PlaybackSettings(isHost = null) }
            }
            item {
                CollapsibleSection(
                    title = stringResource(TLMR.strings.watch_party_section_chat),
                    summary = stringResource(TLMR.strings.watch_party_section_chat_summary),
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    modifier = width,
                ) { ChatSettings() }
            }
            item {
                CollapsibleSection(
                    title = stringResource(TLMR.strings.watch_party_section_video),
                    summary = stringResource(TLMR.strings.watch_party_section_video_summary),
                    icon = Icons.Outlined.Subtitles,
                    modifier = width,
                ) { OverVideoSettings() }
            }
            item {
                CollapsibleSection(
                    title = stringResource(TLMR.strings.watch_party_section_rooms),
                    summary = stringResource(TLMR.strings.watch_party_section_rooms_summary),
                    icon = Icons.Outlined.MeetingRoom,
                    modifier = width,
                ) {
                    RoomReach(options, roomOptions::set)
                    HorizontalDivider()
                    EntryRules(options.settings, onChange = { roomOptions.set(options.copy(settings = it)) })
                    HorizontalDivider()
                    GuestRules(options.settings, onChange = { roomOptions.set(options.copy(settings = it)) })
                }
            }
            item {
                val usedServers = rememberServerChoices().filter(ServerChoice::isEnabled)
                CollapsibleSection(
                    title = stringResource(TLMR.strings.watch_party_section_connection),
                    summary = usedServers.countText(),
                    icon = Icons.Outlined.Dns,
                    modifier = width,
                ) {
                    ActionRow(
                        icon = Icons.Outlined.Dns,
                        title = stringResource(TLMR.strings.watch_party_servers),
                        summary = usedServers.namesText(),
                        onClick = { navigator.push(WatchPartyServersRoute) },
                        opensScreen = true,
                    )
                    PreferenceSwitch(
                        preference = remember { preferences.showOpenRooms() },
                        title = TLMR.strings.watch_party_show_open_rooms,
                        summary = TLMR.strings.watch_party_show_open_rooms_summary,
                    )
                    PreferenceSwitch(
                        preference = remember { preferences.showReachNotice() },
                        title = TLMR.strings.watch_party_show_reach_notice,
                        summary = TLMR.strings.watch_party_show_reach_notice_summary,
                    )
                }
            }
            item { BlockedPeopleSection(width) }
        }
    }
}

@Composable
private fun List<ServerChoice>.countText(): String =
    if (isEmpty()) {
        stringResource(TLMR.strings.watch_party_servers_none_on)
    } else {
        pluralStringResource(TLMR.plurals.watch_party_servers_on, size, size)
    }

/** In the order they are used. */
@Composable
private fun List<ServerChoice>.namesText(): String =
    map { it.displayName() }.joinToString().ifEmpty { stringResource(TLMR.strings.watch_party_servers_summary) }

@Composable
private fun BlockedPeopleSection(modifier: Modifier) {
    val context = LocalContext.current
    val preference = remember { context.appGraph.watchPartyPreferences.blockedPeople() }
    val people by preference.collectAsState()
    CollapsibleSection(
        title = stringResource(TLMR.strings.watch_party_blocked),
        summary = if (people.isEmpty()) {
            stringResource(TLMR.strings.watch_party_blocked_none)
        } else {
            people.joinToString(transform = BlockedPerson::name)
        },
        icon = Icons.Outlined.Block,
        modifier = modifier,
    ) {
        StepText(stringResource(TLMR.strings.watch_party_blocked_summary))
        people.forEach { person ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
            ) {
                ParticipantAvatar(person.name)
                Text(person.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = { preference.set(people - person) }) {
                    Text(stringResource(TLMR.strings.watch_party_unblock))
                }
            }
        }
    }
}

private val MAX_WIDTH = 640.dp
