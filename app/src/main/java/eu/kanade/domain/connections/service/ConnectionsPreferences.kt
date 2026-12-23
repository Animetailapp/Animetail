// AM (CONNECTIONS) -->
package eu.kanade.domain.connections.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.connections.ConnectionsService
import eu.kanade.tachiyomi.data.connections.discord.log.DiscordLogEvent
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class ConnectionsPreferences(
    private val preferenceStore: PreferenceStore,
) {
    fun connectionsUsername(sync: ConnectionsService) = preferenceStore.getString(
        connectionsUsername(sync.id),
        "",
    )

    fun connectionsPassword(sync: ConnectionsService) = preferenceStore.getString(
        connectionsPassword(sync.id),
        "",
    )

    fun setConnectionsCredentials(sync: ConnectionsService, username: String, password: String) {
        connectionsUsername(sync).set(username)
        connectionsPassword(sync).set(password)
    }

    fun connectionsToken(sync: ConnectionsService) = preferenceStore.getString(
        connectionsToken(sync.id),
        "",
    )

    /** Whoever has this address can post in the channel, so it's private like a password. */
    fun discordLogWebhook() = preferenceStore.getString(Preference.privateKey("discord_log_webhook"), "")

    fun discordLogEnabled() = preferenceStore.getBoolean("pref_discord_log_enabled", true)

    fun discordLogEvents() = preferenceStore.getStringSet("pref_discord_log_events", DiscordLogEvent.defaults)

    fun discordLogWeeklySummary() = preferenceStore.getBoolean("pref_discord_log_weekly_summary", false)

    fun discordLogLastSummary() = preferenceStore.getLong(Preference.appStateKey("discord_log_last_summary"), 0L)

    fun enableDiscordRPC() = preferenceStore.getBoolean("pref_enable_discord_rpc", false)

    fun discordOnlyDuringPlayback() = preferenceStore.getBoolean("pref_discord_only_during_playback", false)

    fun discordShowAnime() = preferenceStore.getBoolean("pref_discord_show_anime", true)

    fun discordShowManga() = preferenceStore.getBoolean("pref_discord_show_manga", true)

    /** Minutes a video can be paused before its activity is hidden, 0 to keep it. */
    fun discordHidePausedAfter() = preferenceStore.getInt("pref_discord_hide_paused_after", 0)

    fun discordHideIncognitoActivity() = preferenceStore.getBoolean("pref_discord_hide_incognito_activity", false)

    fun discordTitleInStatus() = preferenceStore.getBoolean("pref_discord_title_in_status", false)

    fun discordRPCStatus() = preferenceStore.getInt("pref_discord_rpc_status", 1)

    fun discordRPCIncognito() = preferenceStore.getBoolean("pref_discord_rpc_incognito", false)

    fun discordRPCIncognitoCategories() = preferenceStore.getStringSet(
        "discord_rpc_incognito_categories",
        emptySet(),
    )

    fun useChapterTitles() = preferenceStore.getBoolean("pref_discord_rpc_use_chapter_titles", false)

    fun discordCustomMessage() = preferenceStore.getString("pref_discord_custom_message", "")

    fun discordShowProgress() = preferenceStore.getBoolean("pref_discord_show_progress", true)

    fun discordShowTimestamp() = preferenceStore.getBoolean("pref_discord_show_timestamp", true)

    fun discordShowButtons() = preferenceStore.getBoolean("pref_discord_show_buttons", true)

    fun discordShowDownloadButton() = preferenceStore.getBoolean("pref_discord_show_download_button", true)

    fun discordShowTrackerButton() = preferenceStore.getBoolean("pref_discord_show_tracker_button", false)

    fun discordShowDiscordButton() = preferenceStore.getBoolean("pref_discord_show_discord_button", true)

    fun discordAccounts() = preferenceStore.getString("discord_accounts", "")

    companion object {

        fun connectionsUsername(syncId: Long) = "pref_anime_connections_username_$syncId"

        private fun connectionsPassword(syncId: Long) = "pref_anime_connections_password_$syncId"

        private fun connectionsToken(syncId: Long) = "connection_token_$syncId"
    }
}
// <-- AM (CONNECTIONS)
