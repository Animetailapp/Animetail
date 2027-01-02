package eu.kanade.domain.connections.service

import eu.kanade.tachiyomi.data.connections.discord.DiscordButton
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.AUTOMATIC
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.DISCORD
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.DOWNLOAD
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.NONE
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.TRACKER
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore

class DiscordButtonPreferencesTest {

    @Test
    fun `someone who never changed the switches keeps download and Discord`() {
        assertEquals(DOWNLOAD to DISCORD, buttons())
    }

    @Test
    fun `the switches of earlier versions are kept`() {
        assertEquals(AUTOMATIC to DISCORD, buttons("tracker_button" to true))
        assertEquals(TRACKER to DISCORD, buttons("tracker_button" to true, "download_button" to false))
        assertEquals(DOWNLOAD to NONE, buttons("discord_button" to false))
        assertEquals(NONE to NONE, buttons("buttons" to false, "tracker_button" to true))
    }

    private fun buttons(vararg switches: Pair<String, Boolean>): Pair<DiscordButton, DiscordButton> {
        val store = InMemoryPreferenceStore(
            switches.asSequence().map { (key, value) ->
                InMemoryPreferenceStore.InMemoryPreference("pref_discord_show_$key", value, value)
            },
        )
        val preferences = ConnectionsPreferences(store)
        return preferences.discordFirstButton().get() to preferences.discordSecondButton().get()
    }
}
