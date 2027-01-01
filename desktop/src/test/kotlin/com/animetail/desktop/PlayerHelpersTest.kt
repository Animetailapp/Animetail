package com.animetail.desktop

import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.player.Av1Detection
import com.animetail.desktop.player.CastPlaybackSpeedController
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.CastStatusJoinGuard
import com.animetail.desktop.player.ChapterSkipPlanner
import com.animetail.desktop.player.DlnaCastService
import com.animetail.desktop.player.LanStreamRelay
import com.animetail.desktop.player.LastVideoMemory
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.MpvPreset
import com.animetail.desktop.player.MpvTrack
import com.animetail.desktop.player.PlaybackEarlyEndDetector
import com.animetail.desktop.player.PlayerSessionMemory
import com.animetail.desktop.player.RememberedTrack
import com.animetail.desktop.player.SubtitleTrackFilter
import com.animetail.desktop.player.TorrentFileEntry
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.player.VideoCacheManager
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.opdetect.AudioFingerprinter
import eu.kanade.tachiyomi.data.opdetect.EpisodeAudio
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetection
import eu.kanade.tachiyomi.data.opdetect.WindowFingerprint
import eu.kanade.tachiyomi.ui.player.cast.direct.CastDeviceDiscovery
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Message
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastEndTracker
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastQueue
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaAutoAdvance
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaContentFeatures
import eu.kanade.tachiyomi.ui.player.utils.AudioLanguageTarget
import eu.kanade.tachiyomi.ui.player.utils.EpisodeCompletionTracker
import eu.kanade.tachiyomi.ui.player.utils.EpisodeProgressSaver
import eu.kanade.tachiyomi.ui.player.utils.EpisodeProgressUpdate
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import eu.kanade.tachiyomi.ui.player.utils.OriginalLanguageResolver
import eu.kanade.tachiyomi.ui.player.utils.PartialSubtitles
import eu.kanade.tachiyomi.ui.player.utils.PlaybackStallDetector
import eu.kanade.tachiyomi.ui.player.utils.SubtitlesForAudio
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.nio.file.Path
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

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

        // Real FFT audio-fingerprint Opening/Ending detection on synthetic PCM (no heuristic!)
        val sr = AudioFingerprinter.SAMPLE_RATE
        fun synthChirp(seconds: Int, seed: Int): ShortArray {
            val rng = Random(seed)
            val total = seconds * sr
            return ShortArray(total) { i ->
                val t = i.toDouble() / sr
                val seg = (t / 0.5).toInt()
                val f1 = 350.0 + ((seg * 173 + seed * 31) % 1200)
                val f2 = 600.0 + ((seg * 97 + seed * 53) % 900)
                val v = 0.45 * sin(2 * PI * f1 * t) + 0.35 * sin(2 * PI * f2 * t) + 0.05 * (rng.nextDouble() - 0.5)
                (v * 20_000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        val sharedOp = synthChirp(25, seed = 7)
        val sharedEd = synthChirp(22, seed = 13)
        // Episode 1: 5s intro + 25s OP + 10s body (head=40s); 10s body + 22s ED + 3s outro (tail=35s)
        val ep1Head = synthChirp(5, 1) + sharedOp + synthChirp(10, 2)
        val ep1Tail = synthChirp(10, 3) + sharedEd + synthChirp(3, 4)
        // Episode 2: 12s intro + 25s OP + 3s body (head=40s); 5s body + 22s ED + 8s outro (tail=35s)
        val ep2Head = synthChirp(12, 5) + sharedOp + synthChirp(3, 6)
        val ep2Tail = synthChirp(5, 8) + sharedEd + synthChirp(8, 9)

        val ep1Audio = EpisodeAudio(
            durationSeconds = 1200.0,
            head = WindowFingerprint(0.0, AudioFingerprinter.fingerprint(ep1Head)),
            tail = WindowFingerprint(1165.0, AudioFingerprinter.fingerprint(ep1Tail)),
        )
        val ep2Audio = EpisodeAudio(
            durationSeconds = 1200.0,
            head = WindowFingerprint(0.0, AudioFingerprinter.fingerprint(ep2Head)),
            tail = WindowFingerprint(1165.0, AudioFingerprinter.fingerprint(ep2Tail)),
        )
        val detected = OpeningEndingDetection.detect(listOf(ep1Audio, ep2Audio))
        val ep1Op = detected[0].firstOrNull { it.type == EpisodeSegment.Type.Opening }
        val ep2Op = detected[1].firstOrNull { it.type == EpisodeSegment.Type.Opening }
        val ep1Ed = detected[0].firstOrNull { it.type == EpisodeSegment.Type.Ending }
        ep1Op.shouldNotBeNull()
        ep2Op.shouldNotBeNull()
        ep1Ed.shouldNotBeNull()
        // Detected offsets must track the real shifted positions
        // (ep1 OP ~5s, ep2 OP ~12s => exact +7s shift, ep1 ED ~1175s)
        io.kotest.assertions.withClue("ep1Op=$ep1Op ep2Op=$ep2Op ep1Ed=$ep1Ed") {
            (ep1Op.startSeconds in 3.0..7.5) shouldBe true
            (ep2Op.startSeconds in 10.0..14.5) shouldBe true
            ((ep2Op.startSeconds - ep1Op.startSeconds) in 6.5..7.5) shouldBe true
            (ep1Op.endSeconds - ep1Op.startSeconds) shouldBeGreaterThan 20.0
            (ep1Ed.startSeconds in 1170.0..1178.0) shouldBe true
            (ep1Ed.endSeconds in 1195.0..1200.0) shouldBe true
        }

        // LastVideoMemory
        LastVideoMemory.clear()
        val vids = listOf(Video("u1", "Mega"), Video("u2", "Mp4Upload"))
        LastVideoMemory.record(42L, "Mp4Upload")
        LastVideoMemory.findIndex(42L, vids) shouldBe 1

        // MpvConfigManager user files discovery
        val userDir = File(tempDir.toFile(), "mpv-user")
        File(userDir, "scripts").apply {
            mkdirs()
            File(this, "stats.lua").writeText("")
        }
        File(userDir, "shaders").apply {
            mkdirs()
            File(this, "Anime4K.glsl").writeText("")
        }
        File(userDir, "fonts").apply {
            mkdirs()
            File(this, "font.ttf").writeText("")
        }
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
        TorrentStreamService.appendTrackersToMagnet("magnet:?xt=urn:btih:ABC", tCfg.parsedTrackers()) shouldContain
            "&tr="

        // VideoCacheManager clear
        val cacheDir = VideoCacheManager.cacheDir(tempDir.toFile()).apply { mkdirs() }
        File(cacheDir, "seg.bin").writeBytes(ByteArray(512))
        VideoCacheManager.clearCache(tempDir.toFile()) shouldBe 512L

        // CastPlaybackSpeedController with rememberSpeed = true
        val stickySpeed = CastPlaybackSpeedController(defaultSpeed = 1.0f, rememberSpeed = true)
        stickySpeed.choose(1.75f) shouldBe 1.75f
        stickySpeed.forLoad(1L, 2L) shouldBe 1.75f
    }

    @Test
    fun `Phase 2 persistence, multi-stream relay, TorrServer settings, and 8 ported Android utils`(
        @TempDir tempDir: Path,
    ) {
        val root = tempDir.toFile()

        // 1. LastVideoMemory & PlayerSessionMemory disk persistence
        LastVideoMemory.init(root)
        LastVideoMemory.record(99L, "Streamwish")
        File(root, "last_played_videos.json").exists() shouldBe true
        // Force reload from disk by clearing reference via a new dir then reloading root
        val otherDir = File(root, "other").apply { mkdirs() }
        LastVideoMemory.init(otherDir)
        LastVideoMemory.findIndex(99L, listOf(Video("u1", "Mega"), Video("u2", "Streamwish"))) shouldBe -1
        LastVideoMemory.init(root)
        LastVideoMemory.findIndex(99L, listOf(Video("u1", "Mega"), Video("u2", "Streamwish"))) shouldBe 1

        PlayerSessionMemory.resetForTest()
        PlayerSessionMemory.init(root)
        PlayerSessionMemory.saveVolume(72)
        PlayerSessionMemory.saveBrightness(-15)
        PlayerSessionMemory.resetForTest()
        PlayerSessionMemory.init(root)
        PlayerSessionMemory.lastVolume shouldBe 72
        PlayerSessionMemory.lastBrightness shouldBe -15

        // 2. LanStreamRelay multi-stream token routes
        val fileA = File(root, "ep1.mp4").apply { writeBytes("AAAA".toByteArray()) }
        val fileB = File(root, "ep2.mp4").apply { writeBytes("BBBBBB".toByteArray()) }
        val relay = LanStreamRelay()
        val client = OkHttpClient()
        try {
            val urlA = relay.start(Video(fileA.absolutePath, "ep1")).getOrThrow()
            val (tokenB, urlB) = relay.register(Video(fileB.absolutePath, "ep2")).getOrThrow()
            client.newCall(Request.Builder().url(urlA).get().build()).execute().use {
                it.body.string() shouldBe "AAAA"
            }
            client.newCall(Request.Builder().url(urlB).get().build()).execute().use {
                it.body.string() shouldBe "BBBBBB"
            }
            relay.unregister(tokenB)
            client.newCall(Request.Builder().url(urlB).get().build()).execute().use {
                it.code shouldBe 404
            }
        } finally {
            relay.stop()
        }

        // 3. TorrServer /settings proxy payload
        val tsCfg = TorrentServerConfig(
            enabled = true,
            cacheSizeMb = 128,
            preloadEnabled = true,
            preloadPercent = 10,
            proxyMode = TorrentProxyMode.PEERS,
            proxyUrl = "socks5://127.0.0.1:9050",
        )
        val payload = TorrentStreamService.buildSettingsPayload(tsCfg)
        payload.getString("action") shouldBe "set"
        val sets = payload.getJSONObject("sets")
        sets.getLong("CacheSize") shouldBe 128L * 1024L * 1024L
        sets.getInt("PreloadCache") shouldBe 10
        sets.getString("ProxyMode") shouldBe "peers"
        sets.getString("ProxyUrl") shouldBe "socks5://127.0.0.1:9050"

        // 4. Ported Android player utils
        LanguageTags.normalize("jpn") shouldBe "ja"
        LanguageTags.normalize("fre") shouldBe "fr"
        LanguageTags.normalize("jp") shouldBe "ja"
        LanguageTags.toMpvAlang(listOf("ja", "es")) shouldContain "jpn"

        val target = AudioLanguageTarget.build(
            animeSetting = AudioLanguageTarget.AUDIO_LANGUAGE_ORIGINAL,
            originalByDefault = false,
            preferred = listOf("es", "en"),
            originalLanguage = "ja",
            sourceLanguage = "es",
        )
        target.languages shouldBe listOf("ja", "es", "en")
        target.settingForLanguage("ja") shouldBe AudioLanguageTarget.AUDIO_LANGUAGE_ORIGINAL

        val subTracks = listOf(
            MpvTrack(1, "sub", "English Signs & Songs", "eng", false),
            MpvTrack(2, "sub", "English (Japanese Audio)", "eng", true),
            MpvTrack(3, "sub", "English Dub", "eng", false),
        )
        PartialSubtitles.isPartial(subTracks[0]) shouldBe true
        PartialSubtitles.completeFirst(subTracks).last().id shouldBe 1
        SubtitlesForAudio.subtitleFor(subTracks, 2, MpvTrack(1, "audio", "English", "eng", true))?.id shouldBe 3

        OriginalLanguageResolver.fromCountryOfOrigin("JP") shouldBe "ja"
        OriginalLanguageResolver.fromMetadata("Frieren", "Original name: 葬送のフリーレン", "en") shouldBe "ja"

        val stall = PlaybackStallDetector(timeoutSeconds = 2)
        stall.start()
        stall.tick(pausedByUser = true) shouldBe false
        stall.tick(pausedByUser = false) shouldBe false
        stall.tick(pausedByUser = false) shouldBe true

        val comp = EpisodeCompletionTracker()
        comp.onEpisodeLoaded(10L)
        comp.complete(10L) shouldBe true
        comp.complete(10L) shouldBe false
        comp.onEpisodeLoaded(11L)
        comp.complete(11L) shouldBe true

        val saved = mutableListOf<EpisodeProgressUpdate>()
        val saver = EpisodeProgressSaver { saved += it }
        runBlocking {
            saver.save(EpisodeProgressUpdate(10L, 120L, 1400L, false))
            saver.save(EpisodeProgressUpdate(10L, 1300L, 1400L, true))
        }
        saved.size shouldBe 2
        saved.last().seen shouldBe true
    }

    @Test
    fun `Google Direct Cast V2 message framing, protocol, mDNS query, queue, state, and end tracker`() {
        // Protobuf wire framing round-trip
        val msg = CastV2Message(
            sourceId = "sender-1",
            destinationId = CastV2Protocol.RECEIVER_ID,
            namespace = CastV2Protocol.NS_RECEIVER,
            payloadUtf8 = CastV2Protocol.getReceiverStatus(42),
        )
        val baos = ByteArrayOutputStream()
        CastV2Message.writeFrame(baos, msg)
        val decoded = CastV2Message.readFrame(DataInputStream(ByteArrayInputStream(baos.toByteArray())))
        decoded shouldBe msg

        // Protocol parsing & LOAD command
        val env = CastV2Protocol.envelope(
            """{"type":"RECEIVER_STATUS","requestId":7,"status":{"applications":""" +
                """[{"appId":"CC1AD845","sessionId":"s1","transportId":"t1",""" +
                """"displayName":"Default Media Receiver"}],"volume":{"level":0.6,"muted":false}}}""",
        )
        env.type shouldBe "RECEIVER_STATUS"
        val rxStatus = CastV2Protocol.receiverStatus(env.body)
        rxStatus.app(CastV2Protocol.DEFAULT_MEDIA_RECEIVER_APP_ID)?.transportId shouldBe "t1"
        rxStatus.volumeLevel shouldBe 0.6

        val loadJson = CastV2Protocol.load(
            requestId = 9,
            sessionId = "s1",
            loadRequest = """{"media":{"contentId":"http://192.168.1.2:8080/stream/abc","metadata":""" +
                """{"title":"Ep 1"},"customData":{"episodeId":101}}}""",
            playbackRate = 1.25,
            startSeconds = 45.0,
        )
        loadJson shouldContain "\"type\":\"LOAD\""
        loadJson shouldContain "\"playbackRate\":1.25"
        loadJson shouldContain "\"currentTime\":45.0"

        // mDNS PTR query builder
        val query = CastDeviceDiscovery.buildPtrQuery("_googlecast._tcp.local")
        query.size shouldBe 12 + 1 + 11 + 1 + 4 + 1 + 5 + 1 + 4

        // DirectCastQueue semantics
        val item1 = DirectCastItem.fromLoadRequest(
            1,
            """{"media":{"contentId":"http://192.168.1.2:8080/stream/a",""" +
                """"metadata":{"title":"Ep 1"},"customData":{"episodeId":10}}}""",
        )
        val item2 = DirectCastItem.fromLoadRequest(
            2,
            """{"media":{"contentId":"https://cdn.example.com/ep2.mp4",""" +
                """"metadata":{"title":"Ep 2"},"customData":{"episodeId":11}}}""",
        )
        item1.servedLocally shouldBe true
        item2.servedLocally shouldBe false
        var q = DirectCastQueue().playNow(item1).enqueue(item2)
        q.current?.id shouldBe 1
        q.next?.id shouldBe 2
        q = q.remove(2)
        q.upcoming.size shouldBe 0
        q = q.restore(2)
        q.next?.id shouldBe 2

        // DirectCastEndTracker: ignores stale end before seeing playback, fires once after active playback
        val endTracker = DirectCastEndTracker()
        endTracker.onLoad(item1.contentId)
        endTracker.isEnd(item1.contentId, ended = true, failed = false) shouldBe false
        endTracker.isEnd(item1.contentId, ended = false, failed = false) shouldBe false
        endTracker.isEnd(item1.contentId, ended = true, failed = false) shouldBe true
        endTracker.isEnd(item1.contentId, ended = true, failed = false) shouldBe false

        // DirectCastState folding & position extrapolation
        val initial = DirectCastState()
            .onAppJoined(rxStatus.app(CastV2Protocol.DEFAULT_MEDIA_RECEIVER_APP_ID)!!)
        val mediaBody = CastV2Protocol.envelope(
            """{"type":"MEDIA_STATUS","status":[{"mediaSessionId":1,"playerState":"PLAYING",""" +
                """"currentTime":10.0,"playbackRate":1.5,"media":{"duration":100.0,""" +
                """"contentId":"http://x/1.mp4","metadata":{"title":"Ep 1"}}}]}""",
        ).body
        val playing = initial.onMediaStatus(CastV2Protocol.mediaStatuses(mediaBody), nowMs = 1000L)
        playing.isPlaying shouldBe true
        playing.estimatedPositionSeconds(nowMs = 5000L) shouldBe 16.0
    }
}
