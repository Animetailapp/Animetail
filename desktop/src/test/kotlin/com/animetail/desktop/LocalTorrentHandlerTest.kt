package com.animetail.desktop

import aniyomi.core.common.torrent.DisabledTorrServerException
import aniyomi.core.common.torrent.bencode.BencodeValue
import aniyomi.core.common.torrent.bencode.BencodeWriter
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.sources.LocalTorrentHandler
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.animesource.model.Video
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.i18n.aniyomi.AYMR
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class LocalTorrentHandlerTest {

    @Test
    fun parsesSingleFileAndMultiFileLocalTorrentWithBencodeParserAndTorrentHelpers() {
        val tempDir = Files.createTempDirectory("animetail-local-torrent-parse").toFile()
        try {
            // 1. Single-file .torrent built via Android's BencodeWriter
            val singleInfo = bDict(
                "length" to BencodeValue.Integer(123_456_789L),
                "name" to bStr("Frieren - 01.mkv"),
                "piece length" to BencodeValue.Integer(262_144L),
                "pieces" to BencodeValue.ByteString(ByteArray(20) { 0x11 }),
            )
            val expectedSingleHash = sha1Hex(encodeBencode(singleInfo))
            val singleTorrentBytes = encodeBencode(
                bDict(
                    "announce" to bStr("udp://tracker.opentrackr.org:1337/announce"),
                    "announce-list" to BencodeValue.List(
                        listOf(
                            BencodeValue.List(listOf(bStr("udp://open.stealth.si:80/announce"))),
                        ),
                    ),
                    "info" to singleInfo,
                ),
            )
            val singleFile = File(tempDir, "frieren_01.torrent").apply { writeBytes(singleTorrentBytes) }

            assertTrue(LocalTorrentHandler.isLocalTorrentPath(singleFile.absolutePath))
            assertTrue(LocalTorrentHandler.isLocalTorrentFile(singleFile.absolutePath))
            assertTrue(LocalTorrentHandler.isLocalTorrentFile(singleFile.toURI().toString()))
            assertFalse(LocalTorrentHandler.isLocalTorrentPath("magnet:?xt=urn:btih:$expectedSingleHash"))
            assertFalse(LocalTorrentHandler.isLocalTorrentPath("https://example.invalid/frieren.torrent"))
            assertFalse(LocalTorrentHandler.isLocalTorrentPath(File(tempDir, "ep01.mkv").absolutePath))

            val parsedSingle = LocalTorrentHandler.parseMetadata(singleFile)
            assertEquals("Frieren - 01.mkv", parsedSingle.title)
            assertEquals(expectedSingleHash, parsedSingle.hash)
            assertEquals(123_456_789L, parsedSingle.torrentSize)
            assertEquals(
                listOf("udp://tracker.opentrackr.org:1337/announce", "udp://open.stealth.si:80/announce"),
                parsedSingle.trackers,
            )
            assertEquals(1, parsedSingle.fileStats?.size)
            assertEquals(1, LocalTorrentHandler.selectFileIndex(parsedSingle))

            val magnet = LocalTorrentHandler.toMagnetLink(parsedSingle)
            assertTrue(magnet.startsWith("magnet:?xt=urn:btih:$expectedSingleHash"))
            assertTrue(magnet.contains("dn=Frieren"))
            assertTrue(magnet.contains("tr=udp"))

            // 2. Multi-file .torrent: selects video over larger/other extras or matches videoTitle via TorrentFileSelector
            val multiInfo = bDict(
                "files" to BencodeValue.List(
                    listOf(
                        bDict(
                            "length" to BencodeValue.Integer(4_096L),
                            "path" to BencodeValue.List(listOf(bStr("README.txt"))),
                        ),
                        bDict(
                            "length" to BencodeValue.Integer(300_000_000L),
                            "path" to BencodeValue.List(listOf(bStr("Season 1"), bStr("Ep01.mkv"))),
                        ),
                        bDict(
                            "length" to BencodeValue.Integer(450_000_000L),
                            "path" to BencodeValue.List(listOf(bStr("Season 1"), bStr("Ep02.mkv"))),
                        ),
                    ),
                ),
                "name" to bStr("Frieren S1 Batch"),
                "piece length" to BencodeValue.Integer(524_288L),
                "pieces" to BencodeValue.ByteString(ByteArray(20) { 0x22 }),
            )
            val expectedMultiHash = sha1Hex(encodeBencode(multiInfo))
            val multiBytes = encodeBencode(bDict("info" to multiInfo))
            val multiFile = File(tempDir, "batch.torrent").apply { writeBytes(multiBytes) }

            val parsedMulti = LocalTorrentHandler.parseMetadata(multiFile)
            assertEquals("Frieren S1 Batch", parsedMulti.title)
            assertEquals(expectedMultiHash, parsedMulti.hash)
            assertEquals(750_004_096L, parsedMulti.torrentSize)
            assertEquals(3, parsedMulti.fileStats?.size)
            // Default selects largest video (Ep02.mkv -> id 3)
            assertEquals(3, LocalTorrentHandler.selectFileIndex(parsedMulti))
            // Title-targeted selection via Android's TorrentFileSelector picks Ep01.mkv -> id 2
            assertEquals(2, LocalTorrentHandler.selectFileIndex(parsedMulti, videoTitle = "Ep01.mkv"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun failsWithDisabledTorrServerExceptionAndAndroidLocalizedMessageWhenDisabled() = runBlocking {
        val tempDir = Files.createTempDirectory("animetail-local-torrent-disabled").toFile()
        val prevLang = LocaleManager.currentStrings.value.languageTag
        try {
            val torrentFile = File(tempDir, "ep.torrent").apply {
                writeBytes(
                    encodeBencode(
                        bDict(
                            "info" to bDict(
                                "length" to BencodeValue.Integer(1024L),
                                "name" to bStr("ep.mkv"),
                                "piece length" to BencodeValue.Integer(16384L),
                                "pieces" to BencodeValue.ByteString(ByteArray(20)),
                            ),
                        ),
                    ),
                )
            }

            val disabledCfg = TorrentServerConfig(enabled = false)
            val result = LocalTorrentHandler.resolveVideo(
                config = disabledCfg,
                video = Video(videoUrl = torrentFile.absolutePath, videoTitle = "Local file (TORRENT)"),
            )
            assertTrue(result.isFailure)
            val error = result.exceptionOrNull()
            assertNotNull(error)
            assertTrue(error is DisabledTorrServerException, "Expected DisabledTorrServerException, got $error")

            LocaleManager.setLanguage("en")
            val enMsg = error!!.formattedMessage
            assertTrue(enMsg.isNotBlank())
            assertEquals(
                LocaleManager.trOrDefault(
                    AYMR.strings.torrserver_disabled.key,
                    AYMR.strings.torrserver_disabled.defaultValue,
                ),
                enMsg,
            )

            LocaleManager.setLanguage("es")
            val esMsg = error.formattedMessage
            assertTrue(esMsg.isNotBlank())
            assertEquals(
                LocaleManager.trOrDefault(
                    AYMR.strings.torrserver_disabled.key,
                    AYMR.strings.torrserver_disabled.defaultValue,
                ),
                esMsg,
            )
        } finally {
            LocaleManager.setLanguage(prevLang)
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun uploadsLocalTorrentToTorrServerAndReturnsPlayableStreamUrl() = runBlocking {
        val tempDir = Files.createTempDirectory("animetail-local-torrent-upload").toFile()
        val infoDict = bDict(
            "files" to BencodeValue.List(
                listOf(
                    bDict(
                        "length" to BencodeValue.Integer(2_048L),
                        "path" to BencodeValue.List(listOf(bStr("notes.txt"))),
                    ),
                    bDict(
                        "length" to BencodeValue.Integer(500_000_000L),
                        "path" to BencodeValue.List(listOf(bStr("Episode_01.mkv"))),
                    ),
                ),
            ),
            "name" to bStr("DemoShow"),
            "piece length" to BencodeValue.Integer(262_144L),
            "pieces" to BencodeValue.ByteString(ByteArray(20) { 0x33 }),
        )
        val expectedHash = sha1Hex(encodeBencode(infoDict))
        val torrentBytes = encodeBencode(bDict("info" to infoDict))
        val torrentFile = File(tempDir, "demo.torrent").apply { writeBytes(torrentBytes) }

        val capturedAuth = AtomicReference<String?>(null)
        val capturedContentType = AtomicReference<String?>(null)
        val uploadCalls = AtomicInteger(0)
        val preloadCalls = AtomicInteger(0)

        val stubServer = object : NanoHTTPD("127.0.0.1", 0) {
            override fun serve(session: IHTTPSession): Response {
                return when {
                    session.uri == "/torrent/upload" && session.method == Method.POST -> {
                        uploadCalls.incrementAndGet()
                        capturedAuth.set(session.headers["authorization"])
                        capturedContentType.set(session.headers["content-type"])
                        val files = mutableMapOf<String, String>()
                        runCatching { session.parseBody(files) }
                        val jsonResp = """
                            {
                              "title": "DemoShow",
                              "hash": "$expectedHash",
                              "torrent_size": 500002048,
                              "file_stats": [
                                {"id": 1, "path": "notes.txt", "length": 2048},
                                {"id": 2, "path": "Episode_01.mkv", "length": 500000000}
                              ]
                            }
                        """.trimIndent()
                        newFixedLengthResponse(Response.Status.OK, "application/json", jsonResp)
                    }

                    session.uri.startsWith("/stream/") && session.parms.containsKey("preload") -> {
                        preloadCalls.incrementAndGet()
                        newFixedLengthResponse(Response.Status.OK, "text/plain", "ok")
                    }

                    else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "not found")
                }
            }
        }
        stubServer.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        try {
            val cfg = TorrentServerConfig(
                enabled = true,
                host = "http://127.0.0.1",
                port = stubServer.listeningPort,
                username = "user",
                password = "secret",
                preloadEnabled = true,
            )
            val resolvedVideo = LocalTorrentHandler.resolveVideo(
                config = cfg,
                video = Video(videoUrl = torrentFile.absolutePath, videoTitle = "Local file (TORRENT)"),
            ).getOrThrow()

            assertEquals(1, uploadCalls.get())
            assertEquals(1, preloadCalls.get())
            assertNotNull(capturedAuth.get())
            assertTrue(capturedAuth.get()!!.startsWith("Basic "))
            assertTrue(capturedContentType.get().orEmpty().contains("multipart/form-data"))
            assertEquals(
                "http://127.0.0.1:${stubServer.listeningPort}/stream/Episode_01.mkv?link=$expectedHash&index=2&play",
                resolvedVideo.videoUrl,
            )
            assertEquals(cfg.authHeader(), resolvedVideo.headers?.get("Authorization"))
        } finally {
            stubServer.stop()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun rejectsCorruptTorrentBytesCleanly() {
        val tempDir = Files.createTempDirectory("animetail-local-torrent-corrupt").toFile()
        try {
            val corrupt = File(tempDir, "broken.torrent").apply { writeText("not-bencode-data") }
            val result = runBlocking {
                LocalTorrentHandler.resolveLocalTorrent(
                    torrentFile = corrupt,
                    config = TorrentServerConfig(enabled = true, port = 1),
                )
            }
            assertTrue(result.isFailure)
            assertFalse(result.exceptionOrNull() is DisabledTorrServerException)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun bStr(value: String): BencodeValue.ByteString =
        BencodeValue.ByteString(value.toByteArray(Charsets.UTF_8))

    private fun bDict(vararg entries: Pair<String, BencodeValue>): BencodeValue.Dictionary {
        val map = java.util.TreeMap<BencodeValue.ByteString, BencodeValue>()
        entries.forEach { (k, v) -> map[bStr(k)] = v }
        return BencodeValue.Dictionary(map)
    }

    private fun encodeBencode(value: BencodeValue): ByteArray {
        val out = ByteArrayOutputStream()
        BencodeWriter.write(value, out)
        return out.toByteArray()
    }

    private fun sha1Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-1")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
