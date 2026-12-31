package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.PeopleAlt
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.RocketLaunch
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.Sync
import tachiyomi.i18n.tail.TLMR

/** What there is to know about each kind of server to choose one. */
internal enum class ServerHelp(
    val icon: ImageVector,
    val title: StringResource,
    /** Fits in a column of the comparison. */
    val shortTitle: StringResource,
    /** What someone who should choose it wants. */
    val need: StringResource,
    /** When it's the one to choose. */
    val bestFor: StringResource,
    val advantages: List<StringResource>,
    val considerations: List<StringResource>,
) {
    App(
        icon = MaterialSymbols.Rounded.RocketLaunch,
        title = TLMR.strings.watch_party_server_app,
        shortTitle = TLMR.strings.watch_party_help_app_short,
        need = TLMR.strings.watch_party_need_usual,
        bestFor = TLMR.strings.watch_party_help_app_best,
        advantages = listOf(
            TLMR.strings.watch_party_help_app_fast,
            TLMR.strings.watch_party_help_app_features,
            TLMR.strings.watch_party_help_app_ready,
        ),
        considerations = listOf(TLMR.strings.watch_party_help_app_limit),
    ),
    Public(
        icon = MaterialSymbols.Rounded.Public,
        title = TLMR.strings.watch_party_server_public,
        shortTitle = TLMR.strings.watch_party_help_public_short,
        need = TLMR.strings.watch_party_need_backup,
        bestFor = TLMR.strings.watch_party_help_public_best,
        advantages = listOf(
            TLMR.strings.watch_party_help_public_several,
            TLMR.strings.watch_party_help_public_features,
        ),
        considerations = listOf(TLMR.strings.watch_party_help_public_slower),
    ),
    Syncplay(
        icon = MaterialSymbols.Rounded.PeopleAlt,
        title = TLMR.strings.watch_party_server_syncplay,
        shortTitle = TLMR.strings.watch_party_help_syncplay_short,
        need = TLMR.strings.watch_party_need_computer,
        bestFor = TLMR.strings.watch_party_help_syncplay_best,
        advantages = listOf(
            TLMR.strings.watch_party_help_syncplay_computer,
            TLMR.strings.watch_party_help_syncplay_sync,
        ),
        considerations = listOf(
            TLMR.strings.watch_party_help_syncplay_features,
            TLMR.strings.watch_party_help_syncplay_password,
            TLMR.strings.watch_party_help_syncplay_expel,
        ),
    ),
    Own(
        icon = MaterialSymbols.Rounded.Storage,
        title = TLMR.strings.watch_party_help_own,
        shortTitle = TLMR.strings.watch_party_help_own_short,
        need = TLMR.strings.watch_party_need_own,
        bestFor = TLMR.strings.watch_party_help_own_best,
        advantages = listOf(
            TLMR.strings.watch_party_help_own_limit,
            TLMR.strings.watch_party_help_own_features,
            TLMR.strings.watch_party_help_own_guests,
        ),
        considerations = listOf(
            TLMR.strings.watch_party_help_own_setup,
            TLMR.strings.watch_party_help_own_address,
        ),
    ),
}

/** A difference between the servers, with the ones that have it. */
internal enum class ServerFeature(val title: StringResource, val servers: Set<ServerHelp>) {
    Sync(TLMR.strings.watch_party_help_feature_sync, EVERY_SERVER),
    Chat(TLMR.strings.watch_party_help_feature_chat, EVERY_SERVER),
    Reactions(TLMR.strings.watch_party_help_feature_reactions, EVERY_SERVER - ServerHelp.Syncplay),
    Password(TLMR.strings.watch_party_help_feature_password, EVERY_SERVER - ServerHelp.Syncplay),
    Encryption(TLMR.strings.watch_party_help_feature_encryption, EVERY_SERVER - ServerHelp.Syncplay),
    Computer(TLMR.strings.watch_party_help_feature_computer, setOf(ServerHelp.Syncplay)),
    NoSetup(TLMR.strings.watch_party_help_feature_ready, EVERY_SERVER - ServerHelp.Own),
}

internal val PartyServer.help: ServerHelp
    get() = when (this) {
        is Relay.Animetail -> ServerHelp.App
        is PartyServer.Public -> ServerHelp.Public
        is PartyServer.Syncplay -> ServerHelp.Syncplay
        is Relay.Own -> ServerHelp.Own
    }

private val EVERY_SERVER = ServerHelp.entries.toSet()
