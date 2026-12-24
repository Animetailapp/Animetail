package com.animetail.desktop

import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.player.Av1Detection
import com.animetail.desktop.player.CastPlaybackSpeedController
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.CastStatusJoinGuard
import com.animetail.desktop.player.ChapterSkipPlanner
import com.animetail.desktop.player.DlnaAutoAdvance
import com.animetail.desktop.player.DlnaCastService
import com.animetail.desktop.player.DlnaContentFeatures
import com.animetail.desktop.player.LanStreamRelay
import com.animetail.desktop.player.LastVideoMemory
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.MpvPreset
import com.animetail.desktop.player.MpvTrack
import com.animetail.desktop.player.OpEdIntervalDetector
import com.animetail.desktop.player.PlaybackEarlyEndDetector
import com.animetail.desktop.player.RememberedTrack
import com.animetail.desktop.player.SubtitleTrackFilter
import com.animetail.desktop.player.TorrentFileEntry
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.player.VideoCacheManager
import eu.kanade.tachiyomi.animesource.model.Video
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class PlayerHelpersTest {

    private val opening = ChapterSkipPlanner.Chapter(
        start = 60.0,
        end = 150.0,
        kind = "opening",
        title = "Opening",
    )
    private val ending = ChapterSkipPlanner.Chapter(
        start = 1320.0,
        end = 1410.0,
        kind = "ending",
        title = "Ending",
    )

    @Test
    fun `ChapterSkipPlanner handles AUTO skip and backward seek suppression`() {
        val planner = ChapterSkipPlanner()
        val settings = ChapterSkipPlanner.Settings(
            openingMode = SkipMode.AUTO,
            endingMode = SkipMode.BUTTON,
            recapMode = SkipMode.OFF,
            countdownSeconds = 5,
            hasNextEpisode = true,
        )

        val first = planner.onPosition("ep1", 61.0, 1420.0, listOf(opening, ending), settings)
        first.shouldBeInstanceOf<ChapterSkipPlanner.Action.SkipTo>().position shouldBe 150.0

        // Re-entering the same chapter after seeking backwards only shows the button
        val reentered = planner.onPosition("ep1", 65.0, 1420.0, listOf(opening, ending), settings)
        reentered.shouldBeInstanceOf<ChapterSkipPlanner.Action.ShowSkipButton>()
    }

    @Test
    fun `ChapterSkipPlanner counts down and triggers PlayNext on ending`() {
        val planner = ChapterSkipPlanner()
        val settings = ChapterSkipPlanner.Settings(
            openingMode = SkipMode.OFF,
            endingMode = SkipMode.PLAY_NEXT,
            recapMode = SkipMode.OFF,
            countdownSeconds = 3,
            hasNextEpisode = true,
        )

        val t0 = planner.onPosition("ep1", 1321.0, 1420.0, listOf(ending), settings)
        val c0 = t0.shouldBeInstanceOf<ChapterSkipPlanner.Action.CountingDown>()
        c0.secondsLeft shouldBe 3
        c0.playNext shouldBe true

        val t1 = planner.onPosition("ep1", 1322.0, 1420.0, listOf(ending), settings)
        t1.shouldBeInstanceOf<ChapterSkipPlanner.Action.CountingDown>().secondsLeft shouldBe 2

        val t2 = planner.onPosition("ep1", 1323.0, 1420.0, listOf(ending), settings)
        t2.shouldBeInstanceOf<ChapterSkipPlanner.Action.CountingDown>().secondsLeft shouldBe 1

        val t3 = planner.onPosition("ep1", 1324.0, 1420.0, listOf(ending), settings)
        t3.shouldBeInstanceOf<ChapterSkipPlanner.Action.PlayNext>()

        // Forward-seeking > 3s during countdown cancels it and falls back to button
        val seekPlanner = ChapterSkipPlanner()
        seekPlanner.onPosition("ep2", 1321.0, 1420.0, listOf(ending), settings)
            .shouldBeInstanceOf<ChapterSkipPlanner.Action.CountingDown>()
        seekPlanner.onPosition("ep2", 1324.5, 1420.0, listOf(ending), settings)
            .shouldBeInstanceOf<ChapterSkipPlanner.Action.ShowSkipButton>()
    }

    @Test
    fun `RememberedTrack encodes decodes and matches tracks across episodes`() {
        val tracks = listOf(
            MpvTrack(id = 1, type = "sub", title = "Spanish (Latin America) Track 1", lang = "spa", selected = true),
            MpvTrack(id = 2, type = "sub", title = "English Full", lang = "eng", selected = false),
        )
        val remembered = RememberedTrack.of(tracks[0])
        val decoded = RememberedTrack.decode(remembered.encode())
        decoded shouldBe remembered

        val nextEpTracks = listOf(
            MpvTrack(id = 1, type = "sub", title = "English Full", lang = "en", selected = false),
            MpvTrack(id = 2, type = "sub", title = "Spanish (Latin America) Track 2", lang = "es", selected = false),
        )
        decoded?.findIn(nextEpTracks)?.id shouldBe 2

        val offDecoded = RememberedTrack.decode(RememberedTrack.OFF.encode())
        offDecoded?.off shouldBe true
        offDecoded?.findIn(nextEpTracks).shouldBeNull()
    }

    @Test
    fun `MpvConfigManager parses options, filters embedded protected keys, and persists files`(@TempDir tempDir: Path) {
        val sample = """
            # Comment line
            profile=high-quality
            wid=12345
            hwdec=auto-copy # inline comment
            deband=yes
            sub-font="Segoe UI"
            [conditional-profile]
            scale=bilinear
        """.trimIndent()

        val allOpts = MpvConfigManager.parseMpvConfOptions(sample, forEmbedded = false)
        allOpts shouldContain ("profile" to "high-quality")
        allOpts shouldContain ("wid" to "12345")
        allOpts shouldContain ("hwdec" to "auto-copy")
        allOpts shouldContain ("deband" to "yes")
        allOpts shouldContain ("sub-font" to "Segoe UI")
        // Stops before conditional profile headers
        allOpts.any { it.first == "scale" } shouldBe false

        val embeddedOpts = MpvConfigManager.parseMpvConfOptions(sample, forEmbedded = true)
        embeddedOpts.any { it.first == "wid" } shouldBe false

        val root = tempDir.toFile()
        MpvConfigManager.saveConfigs(root, MpvPreset.ANIME4K.mpvConfContent, MpvConfigManager.DEFAULT_INPUT_CONF)
            .getOrThrow()
        MpvConfigManager.loadMpvConf(root) shouldBe MpvPreset.ANIME4K.mpvConfContent
        MpvConfigManager.loadInputConf(root) shouldBe MpvConfigManager.DEFAULT_INPUT_CONF
    }

    @Test
    fun `TorrentStreamService detects torrent URLs, builds URLs, and selects largest video file`() {
        TorrentStreamService.isTorrentUrl("magnet:?xt=urn:btih:ABCDEF123456") shouldBe true
        TorrentStreamService.isTorrentUrl("https://example.com/anime.torrent?token=1") shouldBe true
        TorrentStreamService.isTorrentUrl("https://cdn.example.com/video.mp4") shouldBe false

        val cfg = TorrentServerConfig(
            enabled = true,
            host = "127.0.0.1",
            port = 8090,
            username = "admin",
            password = "secret",
        )
        cfg.baseUrl shouldBe "http://127.0.0.1:8090"
        cfg.authHeader().shouldNotBeNull()

        val url = TorrentStreamService.buildStreamUrl(cfg, hash = "abc123", index = 2, title = "ep 02.mkv", play = true)
        url shouldContain "http://127.0.0.1:8090/stream/"
        url shouldContain "link=abc123"
        url shouldContain "index=2"
        url shouldContain "&play"

        val best = TorrentStreamService.pickBestVideoFile(
            listOf(
                TorrentFileEntry(1, "readme.txt", 10_000_000L),
                TorrentFileEntry(2, "Ep01.mkv", 200_000_000L),
                TorrentFileEntry(3, "Ep02.mp4", 450_000_000L),
            ),
        )
        best?.id shouldBe 3
    }

    @Test
    fun `LanStreamRelay announces Content-Length on whole-file, HEAD, and clamped range responses`(
        @TempDir tempDir: Path,
    ) {
        val sampleFile = File(tempDir.toFile(), "sample.mkv")
        val content = ByteArray(1024) { (it % 251).toByte() }
        sampleFile.writeBytes(content)

        // Pure byte-range resolution checks
        LanStreamRelay.resolveByteRange("bytes=0-99", 1024L) shouldBe 0L..99L
        LanStreamRelay.resolveByteRange("bytes=900-5000", 1024L) shouldBe 900L..1023L
        LanStreamRelay.resolveByteRange("bytes=-128", 1024L) shouldBe 896L..1023L
        LanStreamRelay.resolveByteRange("bytes=2000-3000", 1024L).shouldBeNull()

        val relay = LanStreamRelay()
        val client = OkHttpClient()
        try {
            val url = relay.start(Video(videoUrl = sampleFile.absolutePath, videoTitle = "local")).getOrThrow()

            // HEAD must return empty body with full Content-Length + DLNA headers (Android commit #677)
            client.newCall(Request.Builder().url(url).head().build()).execute().use { resp ->
                resp.code shouldBe 200
                resp.header("Content-Length") shouldBe "1024"
                resp.header("Accept-Ranges") shouldBe "bytes"
                resp.header("contentFeatures.dlna.org").shouldNotBeNull()
                resp.header("transferMode.dlna.org") shouldBe "Streaming"
                resp.body.bytes().size shouldBe 0
            }

            // Whole-file GET must announce exact Content-Length
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                resp.code shouldBe 200
                resp.header("Content-Length") shouldBe "1024"
                resp.body.bytes() shouldBe content
            }

            // Partial range GET must return 206 with clamped Content-Range & Content-Length
            client.newCall(
                Request.Builder().url(url).header("Range", "bytes=100-5000").get().build(),
            ).execute().use { resp ->
                resp.code shouldBe 206
                resp.header("Content-Range") shouldBe "bytes 100-1023/1024"
                resp.header("Content-Length") shouldBe "924"
                resp.body.bytes().size shouldBe 924
            }

            // Invalid range must return 416
            client.newCall(
                Request.Builder().url(url).header("Range", "bytes=5000-6000").get().build(),
            ).execute().use { resp ->
                resp.code shouldBe 416
            }
        } finally {
            relay.stop()
        }
    }

    @Test
    fun `DlnaCastService parses device descriptions, content features, and enforces commits 672 675 676`() {
        // DlnaContentFeatures OP=01 for files vs OP=10 for HLS
        DlnaContentFeatures.protocolInfo("video/x-matroska") shouldContain "DLNA.ORG_OP=01"
        DlnaContentFeatures.protocolInfo("application/vnd.apple.mpegurl") shouldContain "DLNA.ORG_OP=10"

        // Device description XML parser
        val xml = """
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <friendlyName>Living Room TV</friendlyName>
                <manufacturer>Sony</manufacturer>
                <modelName>Bravia</modelName>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                    <controlURL>/upnp/control/AVTransport1</controlURL>
                  </service>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:RenderingControl:1</serviceType>
                    <controlURL>/upnp/control/RenderingControl1</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val renderer = DlnaCastService.parseDeviceDescription("http://192.168.1.50:8080/desc.xml", xml)
        renderer.shouldNotBeNull()
        renderer.name shouldBe "Living Room TV"
        renderer.endpoint shouldBe "http://192.168.1.50:8080/upnp/control/AVTransport1"
        renderer.volumeControl?.endpoint shouldBe "http://192.168.1.50:8080/upnp/control/RenderingControl1"

        // Commit #675: ignore receiver statuses predating Direct Cast join
        val guard = CastStatusJoinGuard()
        guard.markJoined(5)
        guard.shouldIgnoreReceiverStatus(3) shouldBe true
        guard.shouldIgnoreReceiverStatus(5) shouldBe true
        guard.shouldIgnoreReceiverStatus(6) shouldBe false
        guard.shouldIgnoreReceiverStatus(null) shouldBe false

        // Commit #676: start every new cast episode at default speed
        val speedCtrl = CastPlaybackSpeedController(defaultSpeed = 1.0f, rememberSpeed = false)
        speedCtrl.choose(1.5f) shouldBe 1.5f
        speedCtrl.forLoad(currentEpisodeKey = 1L, nextEpisodeKey = 1L) shouldBe 1.5f
        speedCtrl.forLoad(currentEpisodeKey = 1L, nextEpisodeKey = 2L) shouldBe 1.0f

        // Commit #672: keep queue on unexpected drop, clear on explicit disconnect
        CastSessionManager.setKeepQueueOnDrop(true)
        CastSessionManager.enqueue(
            listOf(
                CastQueueItem(id = "e1", title = "Ep 1", streamUrl = "http://example.com/1.mp4", episodeId = 1L),
                CastQueueItem(id = "e2", title = "Ep 2", streamUrl = "http://example.com/2.mp4", episodeId = 2L),
            ),
            replace = true,
        )
        CastSessionManager.onSessionDropped("network drop")
        CastSessionManager.state.value.keptQueue.shouldNotBeNull()
        CastSessionManager.state.value.queue.size shouldBe 2

        CastSessionManager.disconnect()
        CastSessionManager.state.value.keptQueue.shouldBeNull()
        CastSessionManager.state.value.queue.size shouldBe 0
    }

    @Test
    fun `Wave 2 player parity helpers handle early end, AV1, DLNA auto-advance, subs, OpEd, cache, and user files`(
        @TempDir tempDir: Path,
    ) {
        // PlaybackEarlyEndDetector detects unrequested EOF jump to final frame
        val detector = PlaybackEarlyEndDetector(maxJumpSeconds = 30f, endMarginSeconds = 60f)
        detector.start()
        detector.onStartPosition(120f)
        detector.onPosition(125f, 1400f) shouldBe true
        detector.onPosition(1400f, 1400f) shouldBe false
        detector.endedEarly(1400f) shouldBe true

        // Av1Detection recognizes playlist codecs, init segment sample entry, and titles
        Av1Detection.declaredInPlaylist("#EXT-X-STREAM-INF:CODECS=\"av01.0.05M.08,mp4a.40.2\"") shouldBe true
        Av1Detection.declaredInPlaylist("#EXT-X-STREAM-INF:CODECS=\"avc1.640028,mp4a.40.2\"") shouldBe false
        Av1Detection.isAv1InitSegment("ftypisom...av01...".toByteArray(Charsets.US_ASCII)) shouldBe true
        Av1Detection.isLikelyAv1Video(Video("https://cdn.example.com/ep1.m3u8", "1080p AV1")) shouldBe true
        Av1Detection.isLikelyAv1Video(Video("https://cdn.example.com/ep1.m3u8", "1080p H264")) shouldBe false

        // DlnaAutoAdvance rules
        DlnaAutoAdvance.isNearEnd(1375.0, 1400.0) shouldBe true
        DlnaAutoAdvance.isNearEnd(1200.0, 1400.0) shouldBe false
        DlnaAutoAdvance.endedAtTheEnd("STOPPED", 1395.0, 1400.0) shouldBe true
        DlnaAutoAdvance.endedAtTheEnd("STOPPED", 600.0, 1400.0) shouldBe false
        DlnaAutoAdvance.movedToPrepared("http://a/1?x=1&amp;y=2", "http://a/1?x=1&y=2") shouldBe true

        // Subtitle whitelist/blacklist filtering
        val subs = listOf(
            MpvTrack(1, "sub", "English Signs", "eng", false),
            MpvTrack(2, "sub", "Spanish Full", "spa", false),
            MpvTrack(3, "sub", "French", "fra", false),
        )
        SubtitleTrackFilter.pickPreferredTrack(subs, "eng,spa", "spa,fra", "signs")?.id shouldBe 2

        // OpEdIntervalDetector produces OP/ED fallback only when no chapters exist on TV-length episodes
        OpEdIntervalDetector.detectFallbackIntervals(1420.0, 0).size shouldBe 2
        OpEdIntervalDetector.detectFallbackIntervals(1420.0, 3).size shouldBe 0
        OpEdIntervalDetector.detectFallbackIntervals(300.0, 0).size shouldBe 0

        // LastVideoMemory
        LastVideoMemory.clear()
        val vids = listOf(Video("u1", "Mega"), Video("u2", "Mp4Upload"))
        LastVideoMemory.record(42L, "Mp4Upload")
        LastVideoMemory.findIndex(42L, vids) shouldBe 1

        // MpvConfigManager user files discovery
        val userDir = File(tempDir.toFile(), "mpv-user")
        File(userDir, "scripts").apply { mkdirs(); File(this, "stats.lua").writeText("") }
        File(userDir, "shaders").apply { mkdirs(); File(this, "Anime4K.glsl").writeText("") }
        File(userDir, "fonts").apply { mkdirs(); File(this, "font.ttf").writeText("") }
        val discovered = MpvConfigManager.discoverUserFiles(userDir.absolutePath)
        discovered.scripts.size shouldBe 1
        discovered.shaders.size shouldBe 1
        discovered.fontsDir.shouldNotBeNull()

        // Torrent trackers + proxy validation
        val tCfg = TorrentServerConfig(
            enabled = true,
            proxyMode = TorrentProxyMode.FULL,
            proxyUrl = "socks5://127.0.0.1:9050",
            trackers = "udp://tracker.opentrackr.org:1337/announce",
        )
        tCfg.isValidProxyUrl() shouldBe true
        TorrentStreamService.appendTrackersToMagnet("magnet:?xt=urn:btih:ABC", tCfg.parsedTrackers()) shouldContain "&tr="

        // VideoCacheManager clear
        val cacheDir = VideoCacheManager.cacheDir(tempDir.toFile()).apply { mkdirs() }
        File(cacheDir, "seg.bin").writeBytes(ByteArray(512))
        VideoCacheManager.clearCache(tempDir.toFile()) shouldBe 512L

        // CastPlaybackSpeedController with rememberSpeed = true
        val stickySpeed = CastPlaybackSpeedController(defaultSpeed = 1.0f, rememberSpeed = true)
        stickySpeed.choose(1.75f) shouldBe 1.75f
        stickySpeed.forLoad(1L, 2L) shouldBe 1.75f
    }
}
