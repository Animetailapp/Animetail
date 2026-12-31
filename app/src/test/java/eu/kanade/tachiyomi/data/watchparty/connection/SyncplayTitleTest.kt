package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.syncplayTitle
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.watchedContentOf
import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SyncplayTitleTest {
    @Test
    fun `the episode is recognized from the name of the file`() {
        listOf(
            WatchedContent("Dandadan", 5.0, "Episode 5", "Source") to "Dandadan - 5",
            WatchedContent("Steins - Gate 0", 12.5, "Special", "Source") to "Steins - Gate 0 - 12.5",
            WatchedContent("Season 2", 100.0, "100", "Source", seriesTitle = "Bleach") to "Bleach · Season 2 - 100",
        ).forEach { (content, title) ->
            assertEquals(title, content.syncplayTitle())
            assertTrue(watchedContentOf(title, null).isSameAs(content))
        }
    }
}
