package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Hoster.Companion.toHosterList
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

class HosterListRetryTest {

    private val voe = Hoster(hosterUrl = "https://voe.sx/e/1", hosterName = "SUB Voe")
    private val video = Video(videoUrl = "https://cdn.example/master.m3u8", videoTitle = "Voe - 720p")
    private val delays = listOf(1.seconds, 3.seconds)

    @Test
    fun `a list without servers is empty or holds only empty video lists`() {
        assertTrue(emptyList<Hoster>().hasNoServers())
        assertTrue(emptyList<Video>().toHosterList().hasNoServers())
        assertFalse(listOf(voe).hasNoServers())
        assertFalse(listOf(video).toHosterList().hasNoServers())
    }

    @Test
    fun `servers found on the first try are returned without asking again`() = runTest {
        var calls = 0
        val hosters = fetchHostersRetrying(delays) {
            calls++
            listOf(voe)
        }
        assertEquals(listOf(voe), hosters)
        assertEquals(1, calls)
    }

    @Test
    fun `an answer without servers is asked again`() = runTest {
        val answers = ArrayDeque(listOf(emptyList(), listOf(voe)))
        assertEquals(listOf(voe), fetchHostersRetrying(delays) { answers.removeFirst() })
    }

    @Test
    fun `a connection error is asked again`() = runTest {
        var calls = 0
        val hosters = fetchHostersRetrying(delays) {
            if (calls++ == 0) throw IOException("timeout")
            listOf(voe)
        }
        assertEquals(listOf(voe), hosters)
    }

    @Test
    fun `a busy server is asked again`() = runTest {
        var calls = 0
        val hosters = fetchHostersRetrying(delays) {
            if (calls++ == 0) throw HttpException(503)
            listOf(voe)
        }
        assertEquals(listOf(voe), hosters)
    }

    @Test
    fun `an error that won't pass is thrown right away`() = runTest {
        var calls = 0
        val error = runCatching {
            fetchHostersRetrying(delays) {
                calls++
                throw HttpException(404)
            }
        }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(1, calls)
    }

    @Test
    fun `a rate limit is not asked again`() = runTest {
        var calls = 0
        val error = runCatching {
            fetchHostersRetrying(delays) {
                calls++
                throw HttpException(429)
            }
        }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(1, calls)
    }

    @Test
    fun `a used up bandwidth quota is not asked again`() = runTest {
        var calls = 0
        val error = runCatching {
            fetchHostersRetrying(delays) {
                calls++
                throw HttpException(509)
            }
        }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(1, calls)
    }

    @Test
    fun `gives up with the last answer once the retries run out`() = runTest {
        var calls = 0
        val hosters = fetchHostersRetrying(delays) {
            calls++
            emptyList()
        }
        assertTrue(hosters.isEmpty())
        assertEquals(3, calls)
    }

    @Test
    fun `the last error is thrown once the retries run out`() = runTest {
        val error = runCatching { fetchHostersRetrying(delays) { throw IOException("timeout") } }.exceptionOrNull()
        assertTrue(error is IOException)
    }

    @Test
    fun `no delays means a single request`() = runTest {
        var calls = 0
        fetchHostersRetrying(emptyList()) {
            calls++
            emptyList()
        }
        assertEquals(1, calls)
    }
}
