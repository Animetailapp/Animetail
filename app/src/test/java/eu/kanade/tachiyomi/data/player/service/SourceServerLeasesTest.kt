package eu.kanade.tachiyomi.data.player.service

import eu.kanade.tachiyomi.animesource.model.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class SourceServerLeasesTest {

    private val sourceServer = HttpServer()
    private val otherSourceServer = HttpServer()
    private val download = Any()
    private val cast = Any()

    @AfterEach
    fun releaseAll() {
        SourceServerLeases.release(download)
        SourceServerLeases.release(cast)
    }

    @Test
    fun `a finished download leaves the server running for the episode being cast`() {
        assertNotNull(SourceServerLeases.acquire(cast, sourceServer))
        SourceServerLeases.acquire(download, sourceServer)

        SourceServerLeases.release(download)

        assertTrue(sourceServer.isRunning())
    }

    @Test
    fun `the server stops once its last holder releases it`() {
        SourceServerLeases.acquire(cast, sourceServer)
        SourceServerLeases.acquire(download, sourceServer)

        SourceServerLeases.release(download)
        SourceServerLeases.release(cast)

        assertFalse(sourceServer.isRunning())
    }

    @Test
    fun `taking the same server again keeps it on the same port`() {
        val port = SourceServerLeases.acquire(cast, sourceServer)

        assertEquals(port, SourceServerLeases.acquire(cast, sourceServer))
        assertTrue(sourceServer.isRunning())
    }

    @Test
    fun `moving to another source's server releases the previous one`() {
        SourceServerLeases.acquire(cast, sourceServer)

        SourceServerLeases.acquire(cast, otherSourceServer)

        assertFalse(sourceServer.isRunning())
        assertTrue(otherSourceServer.isRunning())
    }

    @Test
    fun `a source server that throws on start is reported as not started`() {
        val failingServer = object : HttpServer() {
            override fun start() = throw IOException("Address already in use")
        }

        assertNull(SourceServerLeases.acquire(cast, failingServer))
    }
}
