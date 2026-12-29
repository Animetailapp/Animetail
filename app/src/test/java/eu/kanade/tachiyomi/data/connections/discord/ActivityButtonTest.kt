package eu.kanade.tachiyomi.data.connections.discord

import android.content.Context
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.AUTOMATIC
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.DISCORD
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.DOWNLOAD
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.NONE
import eu.kanade.tachiyomi.data.connections.discord.DiscordButton.TRACKER
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ActivityButtonTest {

    private val context = mockk<Context> { every { getString(any(), any()) } returns "View on AniList" }
    private val tracked = TrackerLink("AniList", "https://anilist.co/anime/1")

    @Test
    fun `the buttons keep the order they were chosen in`() {
        assertEquals(listOf("Discord", "View on AniList"), labels(tracked, DISCORD, TRACKER))
        assertEquals(listOf("View on AniList", "Download"), labels(tracked, TRACKER, DOWNLOAD))
    }

    @Test
    fun `automatic is the tracker, or the download without tracking`() {
        assertEquals(listOf("View on AniList", "Discord"), labels(tracked, AUTOMATIC, DISCORD))
        assertEquals(listOf("Download", "Discord"), labels(null, AUTOMATIC, DISCORD))
    }

    @Test
    fun `automatic never repeats the other button`() {
        assertEquals(listOf("Download", "View on AniList"), labels(tracked, AUTOMATIC, TRACKER))
        assertEquals(listOf("Download"), labels(null, AUTOMATIC, DOWNLOAD))
    }

    @Test
    fun `a tracker button is left out of entries without tracking`() {
        assertEquals(listOf("Discord"), labels(null, TRACKER, DISCORD))
        assertEquals(emptyList<String>(), labels(null, NONE, NONE))
    }

    private fun labels(trackerLink: TrackerLink?, vararg choices: DiscordButton) =
        activityButtons(context, choices.toList(), trackerLink).map { it.label }
}
