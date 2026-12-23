package eu.kanade.tachiyomi.data.connections.discord.log

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DiscordWebhookTest {

    @Test
    fun `accepts the address copied from Discord`() {
        assertNotNull(discordWebhookUrl(" https://discord.com/api/webhooks/123/abc-DEF_9 "))
        assertNotNull(discordWebhookUrl("https://canary.discord.com/api/v10/webhooks/123/abc"))
    }

    @Test
    fun `rejects anything that isn't a Discord webhook`() {
        assertNull(discordWebhookUrl(""))
        assertNull(discordWebhookUrl("http://discord.com/api/webhooks/123/abc"))
        assertNull(discordWebhookUrl("https://discord.com.example.org/api/webhooks/123/abc"))
        assertNull(discordWebhookUrl("https://discord.com/channels/123/456"))
        assertNull(discordWebhookUrl("https://discord.com/api/webhooks/123"))
    }

    @Test
    fun `a title can't mention anyone`() {
        val message = discordMessage("@everyone", "", null)

        assertEquals(0, message.getValue("allowed_mentions").jsonObject.getValue("parse").jsonArray.size)
    }

    @Test
    fun `only covers from the internet are sent`() {
        fun cover(url: String?) =
            discordMessage("", "", url).getValue("embeds").jsonArray.single().jsonObject["thumbnail"]

        assertNotNull(cover("https://example.org/cover.jpg"))
        assertNull(cover("file:///storage/emulated/0/cover.jpg"))
        assertNull(cover(null))
    }
}
