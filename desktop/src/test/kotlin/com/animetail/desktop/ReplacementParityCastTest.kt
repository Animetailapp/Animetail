package com.animetail.desktop

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.LanStreamRelay
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.CastTriedServers
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Message
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastUiState
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaAutoAdvance
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaContentFeatures
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.nio.file.Files

class ReplacementParityCastTest {

    @Test
    fun castPlaybackSpeedMatchesRangeClampingAndEpisodeResetSemantics() {
        assertEquals(listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f), CastPlaybackSpeed.SPEEDS)

        val sent = mutableListOf<Double>()
        var remember = false
        val speed = CastPlaybackSpeed(rememberSpeed = { remember }, onSendSpeed = { sent.add(it) })

        // Clamping to [0.5, 2.0]
        speed.choose(0.1f)
        assertEquals(0.5f, speed.current)
        speed.choose(3.5f)
        assertEquals(2.0f, speed.current)
        speed.choose(1.5f)
        assertEquals(1.5f, speed.current)

        // New episode resets to 1.0 when rememberSpeed is false
        assertEquals(1.0, speed.forLoad(currentEpisodeId = 1L, nextEpisodeId = 2L))
        assertEquals(1.0f, speed.current)

        // New episode preserves chosen speed when rememberSpeed is true
        remember = true
        speed.choose(1.25f)
        assertEquals(1.25, speed.forLoad(currentEpisodeId = 2L, nextEpisodeId = 3L))
        assertEquals(1.25f, speed.current)

        // onStatusUpdated re-applies speed when receiver starts playing at 1.0
        sent.clear()
        speed.onStatusUpdated(episodeId = 4L, isIdle = false, isPlaying = true, receiverRate = 1.0)
        assertEquals(listOf(1.25), sent)

        // Same episode while already playing should not re-send
        sent.clear()
        speed.onStatusUpdated(episodeId = 4L, isIdle = false, isPlaying = true, receiverRate = 1.0)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun castTriedServersTracksFallbackOrderAndNoHosterListVideos() {
        val epId = 987_654L
        CastTriedServers.forget(epId)
        try {
            val realHoster = Hoster(hosterName = "StreamTape", videoList = emptyList())
            val placeholderHoster = Hoster(hosterName = Hoster.NO_HOSTER_LIST, videoList = emptyList())
            val video = Video(videoUrl = "https://example.invalid/v.mp4", videoTitle = "Mp4Upload - 1080p")

            assertTrue(CastTriedServers.of(epId).isEmpty())
            assertNull(CastTriedServers.lastOf(epId))
            assertEquals(0, CastTriedServers.nextRetry(epId))
            assertEquals(1, CastTriedServers.nextRetry(epId))

            val serverFromHoster = CastTriedServers.serverOf(realHoster, video)
            assertEquals("StreamTape", serverFromHoster)
            CastTriedServers.add(epId, serverFromHoster)
            assertTrue(CastTriedServers.isTried(CastTriedServers.of(epId), realHoster, video))
            assertEquals("StreamTape", CastTriedServers.lastOf(epId))

            val serverFromPlaceholder = CastTriedServers.serverOf(placeholderHoster, video)
            assertFalse(CastTriedServers.isTried(CastTriedServers.of(epId), placeholderHoster, video))
            CastTriedServers.add(epId, serverFromPlaceholder)
            assertTrue(CastTriedServers.isTried(CastTriedServers.of(epId), placeholderHoster, video))
            assertEquals(2, CastTriedServers.of(epId).size)
        } finally {
            CastTriedServers.forget(epId)
        }
        assertTrue(CastTriedServers.of(epId).isEmpty())
    }

    @Test
    fun dlnaAutoAdvanceAndContentFeaturesMatchProtocolInfoAndSeekModes() {
        assertTrue(DlnaAutoAdvance.isNearEnd(positionSeconds = 1175.0, durationSeconds = 1200.0))
        assertFalse(DlnaAutoAdvance.isNearEnd(positionSeconds = 1100.0, durationSeconds = 1200.0))
        assertTrue(DlnaAutoAdvance.isAtTheEnd(positionSeconds = 1192.0, durationSeconds = 1200.0))
        assertFalse(DlnaAutoAdvance.isAtTheEnd(positionSeconds = 1180.0, durationSeconds = 1200.0))
        assertTrue(DlnaAutoAdvance.endedAtTheEnd("STOPPED", 1195.0, 1200.0))
        assertTrue(DlnaAutoAdvance.endedAtTheEnd("NO_MEDIA_PRESENT", 1195.0, 1200.0))
        assertFalse(DlnaAutoAdvance.endedAtTheEnd("PLAYING", 1195.0, 1200.0))
        assertFalse(DlnaAutoAdvance.endedAtTheEnd("STOPPED", 500.0, 1200.0))

        // Byte-seek (OP=01) for MP4 vs time-seek (OP=10) for HLS
        val mp4Headers = DlnaContentFeatures.responseHeaders("video/mp4")
        val hlsHeaders = DlnaContentFeatures.responseHeaders("application/vnd.apple.mpegurl")
        assertTrue(mp4Headers["contentFeatures.dlna.org"]!!.startsWith("DLNA.ORG_OP=01;"))
        assertTrue(hlsHeaders["contentFeatures.dlna.org"]!!.startsWith("DLNA.ORG_OP=10;"))
        assertEquals("Streaming", mp4Headers["transferMode.dlna.org"])
        assertEquals("Streaming", hlsHeaders["transferMode.dlna.org"])
        assertTrue(DlnaContentFeatures.protocolInfo("video/mp4").startsWith("http-get:*:video/mp4:DLNA.ORG_OP=01;"))
        assertTrue(
            DlnaContentFeatures.protocolInfo("application/x-mpegurl")
                .startsWith("http-get:*:application/x-mpegurl:DLNA.ORG_OP=10;"),
        )
    }

    @Test
    fun castV2MessageFramingAndLanStreamRelayHeadGetRangeParity() {
        // CastV2 protobuf frame round-trip
        val msg = CastV2Message(
            sourceId = "sender-0",
            destinationId = "receiver-0",
            namespace = "urn:x-cast:com.google.cast.media",
            payloadUtf8 = """{"type":"GET_STATUS","requestId":1}""",
        )
        val out = ByteArrayOutputStream()
        CastV2Message.writeFrame(out, msg)
        val rawFrame = out.toByteArray()
        assertTrue(rawFrame.size > 4)
        val decoded = CastV2Message.readFrame(DataInputStream(ByteArrayInputStream(rawFrame)))
        assertEquals(msg, decoded)

        // LanStreamRelay HEAD, full GET (200), and Range GET (206) parity with DlnaContentFeatures
        val tempFile = Files.createTempFile("cast-relay-parity", ".mp4").toFile()
        val payload = ByteArray(1024) { (it % 251).toByte() }
        tempFile.writeBytes(payload)
        val relay = LanStreamRelay()
        val client = OkHttpClient()
        try {
            val url = relay.start(Video(videoUrl = tempFile.absolutePath, videoTitle = "parity.mp4")).getOrThrow()
            val expectedDlna = DlnaContentFeatures.responseHeaders("video/mp4")

            client.newCall(Request.Builder().url(url).head().build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertEquals("1024", resp.header("Content-Length"))
                assertEquals("bytes", resp.header("Accept-Ranges"))
                assertEquals(expectedDlna["contentFeatures.dlna.org"], resp.header("contentFeatures.dlna.org"))
                assertEquals(expectedDlna["transferMode.dlna.org"], resp.header("transferMode.dlna.org"))
            }

            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertEquals("1024", resp.header("Content-Length"))
                assertArrayEquals(payload, resp.body.bytes())
            }

            client.newCall(
                Request.Builder().url(url).header("Range", "bytes=100-199").get().build(),
            ).execute().use { resp ->
                assertEquals(206, resp.code)
                assertEquals("bytes 100-199/1024", resp.header("Content-Range"))
                assertEquals("100", resp.header("Content-Length"))
                assertArrayEquals(payload.copyOfRange(100, 200), resp.body.bytes())
            }
        } finally {
            relay.stop()
            tempFile.delete()
        }
    }

    @Test
    fun castSessionManagerStateAndDirectCastUiStateKeepQueueOnDisconnect() {
        val uiDefaults = DirectCastUiState()
        assertEquals(CastPlaybackStatus.DISCONNECTED, uiDefaults.status)
        assertEquals(1f, uiDefaults.speed)
        assertEquals(1f, uiDefaults.volume)
        assertFalse(uiDefaults.muted)

        CastSessionManager.applySettings(AppSettings())
        CastSessionManager.setKeepQueueOnDrop(true)
        val item = CastQueueItem(
            id = "ep-parity-1",
            title = "Parity Show",
            subtitle = "Episode 1",
            coverUrl = null,
            video = Video(videoUrl = "https://example.invalid/ep1.mp4", videoTitle = "1080p"),
        )
        CastSessionManager.enqueue(listOf(item), replace = true, autoPlay = false)
        assertEquals(1, CastSessionManager.state.value.queue.size)

        // Unexpected drop with keepQueueOnDrop = true preserves queue & saves snapshot (commit #672)
        CastSessionManager.onSessionDropped("network error")
        val afterDrop = CastSessionManager.state.value
        assertEquals(CastPlaybackStatus.DISCONNECTED, afterDrop.status)
        assertEquals(1, afterDrop.queue.size)
        assertEquals(1, afterDrop.keptQueue?.items?.size)
        assertEquals("network error", afterDrop.errorMessage)

        // Explicit user disconnect clears queue and snapshot (commit #672)
        CastSessionManager.disconnect()
        val afterDisconnect = CastSessionManager.state.value
        assertEquals(CastPlaybackStatus.DISCONNECTED, afterDisconnect.status)
        assertTrue(afterDisconnect.queue.isEmpty())
        assertNull(afterDisconnect.keptQueue)

        // DirectCastController wires CastPlaybackSpeed (forLoad reset vs rememberSpeed)
        var rememberDirectSpeed = false
        val directCtrl = DirectCastController(rememberSpeed = { rememberDirectSpeed })
        directCtrl.choosePlaybackSpeed(1.5f)
        assertEquals(1.5f, directCtrl.playbackSpeed.current)
        directCtrl.playNow(
            DirectCastItem(
                id = 1,
                loadRequest = "{}",
                title = "Show",
                subtitle = "Ep 1",
                imageUrl = null,
                episodeId = 101L,
            ),
        )
        // First item replaces null -> resets to 1.0f when rememberSpeed is false
        assertEquals(1.0f, directCtrl.playbackSpeed.current)
        rememberDirectSpeed = true
        directCtrl.choosePlaybackSpeed(1.75f)
        directCtrl.playNow(
            DirectCastItem(
                id = 2,
                loadRequest = "{}",
                title = "Show",
                subtitle = "Ep 2",
                imageUrl = null,
                episodeId = 102L,
            ),
        )
        assertEquals(1.75f, directCtrl.playbackSpeed.current)

        // Clean up global singleton queue
        CastSessionManager.clearQueue()
        assertTrue(CastSessionManager.state.value.queue.isEmpty())
    }
}
