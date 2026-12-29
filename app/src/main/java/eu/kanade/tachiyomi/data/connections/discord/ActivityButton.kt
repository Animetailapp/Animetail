package eu.kanade.tachiyomi.data.connections.discord

import android.content.Context
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.connections.service.ConnectionsPreferences
import tachiyomi.i18n.tail.TLMR

/** What each of the two buttons Discord allows can show. */
enum class DiscordButton(val stringRes: StringResource) {
    /** The tracker's page, or the download for an entry without tracking. */
    AUTOMATIC(TLMR.strings.discord_button_automatic),
    TRACKER(TLMR.strings.discord_button_tracker),
    DOWNLOAD(TLMR.strings.discord_button_download),
    DISCORD(TLMR.strings.discord_button_server),
    NONE(TLMR.strings.discord_button_none),
}

data class ActivityButton(val label: String, val url: String)

internal val ConnectionsPreferences.discordButtons: List<DiscordButton>
    get() = listOf(discordFirstButton().get(), discordSecondButton().get())

internal fun activityButtons(
    context: Context,
    choices: List<DiscordButton>,
    trackerLink: TrackerLink?,
): List<ActivityButton> {
    val available = buildMap {
        if (trackerLink != null) {
            put(DiscordButton.TRACKER, ActivityButton(trackerLink.label(context), trackerLink.url))
        }
        put(DiscordButton.DOWNLOAD, ActivityButton(DOWNLOAD_BUTTON_LABEL, DOWNLOAD_BUTTON_URL))
        put(DiscordButton.DISCORD, ActivityButton(DISCORD_BUTTON_LABEL, DISCORD_BUTTON_URL))
    }
    val automatic = listOf(DiscordButton.TRACKER, DiscordButton.DOWNLOAD).firstOrNull {
        it in available && it !in choices
    }
    return choices
        .mapNotNull { choice -> available[if (choice == DiscordButton.AUTOMATIC) automatic else choice] }
        .distinct()
}
