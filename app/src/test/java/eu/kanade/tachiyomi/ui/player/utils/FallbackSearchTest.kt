package eu.kanade.tachiyomi.ui.player.utils

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FallbackSearchTest {

    private fun TestScope.fallbackSearch() = FallbackSearch(backgroundScope, StandardTestDispatcher(testScheduler))

    @Test
    fun `reports while a search runs start no second search`() = runTest {
        // Every extraction worker reports that no video is left; only the first one searches
        val search = fallbackSearch()
        val answer = CompletableDeferred<Unit>()
        var searches = 0

        assertTrue(
            search.start {
                searches++
                answer.await()
            },
        )
        runCurrent()
        assertFalse(search.start { searches++ })
        runCurrent()

        assertEquals(1, searches)
    }

    @Test
    fun `once a source is handed over, its failures may search for the next one`() = runTest {
        val search = fallbackSearch()
        val sourcePlaying = CompletableDeferred<Unit>()

        search.start { handOff ->
            handOff()
            // Its hosters are loading; they may fail before this coroutine ends
            sourcePlaying.await()
        }
        runCurrent()

        assertTrue(search.start { })
    }

    @Test
    fun `a search that ends without a source lets the next report search again`() = runTest {
        val search = fallbackSearch()
        search.start { }
        runCurrent()

        assertTrue(search.start { })
    }

    @Test
    fun `cancel ends a search waiting on the user, so it can't leak`() = runTest {
        // The match dialog waits for an answer that never comes once the episode changes
        val search = fallbackSearch()
        var cancelled = false
        search.start {
            try {
                awaitCancellation()
            } finally {
                cancelled = true
            }
        }
        runCurrent()

        search.cancel()
        runCurrent()

        assertTrue(cancelled)
        assertTrue(search.start { })
    }

    @Test
    fun `a restart replaces the running search, which can't end the new one`() = runTest {
        val search = fallbackSearch()
        var firstCancelled = false
        search.start {
            try {
                awaitCancellation()
            } finally {
                firstCancelled = true
            }
        }
        runCurrent()

        val secondRunning = CompletableDeferred<Unit>()
        assertTrue(search.start(restart = true) { secondRunning.await() })
        runCurrent()

        assertTrue(firstCancelled)
        // The cancelled search finished, but the new one is still searching
        assertFalse(search.start { })
    }
}
