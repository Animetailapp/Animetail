package eu.kanade.tachiyomi.data.connections.discord.log

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR

/** What can be written to the Discord channel. The names are stored in the preferences. */
enum class DiscordLogEvent(val label: StringResource) {
    EPISODE_STARTED(TLMR.strings.discord_log_event_episode_started),
    EPISODE_SEEN(TLMR.strings.discord_log_event_episode_seen),
    ANIME_FINISHED(TLMR.strings.discord_log_event_anime_finished),
    CHAPTER_STARTED(TLMR.strings.discord_log_event_chapter_started),
    CHAPTER_READ(TLMR.strings.discord_log_event_chapter_read),
    MANGA_FINISHED(TLMR.strings.discord_log_event_manga_finished),
    ;

    companion object {
        val defaults = setOf(EPISODE_SEEN, ANIME_FINISHED, CHAPTER_READ, MANGA_FINISHED).map { it.name }.toSet()
    }
}
