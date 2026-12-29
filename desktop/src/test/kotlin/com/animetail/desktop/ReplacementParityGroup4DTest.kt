package com.animetail.desktop

import aniyomi.core.common.torrent.TorrentHelpers
import aniyomi.core.common.torrent.bencode.BencodeValue
import aniyomi.core.common.torrent.bencode.BencodeWriter
import com.animetail.desktop.data.LibrarySearchEngine
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionRepoService
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.torrentutils.TorrentUtils
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import mihon.core.archive.ArchiveReader
import mihon.core.archive.ZipWriter
import mihon.data.extension.model.NetworkAnimeExtensionStore
import mihon.data.extension.model.NetworkExtensionStore
import mihon.data.extension.model.NetworkLegacyExtension
import mihon.data.extension.model.NetworkLegacyExtensionRepo
import mihon.domain.library.model.search.AndNode
import mihon.domain.library.model.search.ComparisonField
import mihon.domain.library.model.search.ComparisonQueryNode
import mihon.domain.library.model.search.FieldQueryNode
import mihon.domain.library.model.search.GeneralQueryNode
import mihon.domain.library.model.search.MangaField
import mihon.domain.library.model.search.OrNode
import mihon.domain.library.model.search.QueryNode
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.CompressionMethod
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.source.local.io.ArchiveAnime
import tachiyomi.source.local.io.ArchiveManga
import tachiyomi.source.local.io.Format
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.TreeMap
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipFile
import net.lingala.zip4j.ZipFile as Zip4jFile

/**
 * Verifies behavioral parity between desktop Group 4D replacement implementations (class B in #478)
 * and their Android / pure-JVM counterparts, explicitly documenting real parity gaps discovered.
 */
class ReplacementParityGroup4DTest {

    // -------------------------------------------------------------------------
    // 1. Archive / ZIP: ZipWriter & ArchiveReader vs zip4j & java.util.zip.ZipFile
    // -------------------------------------------------------------------------

    @Test
    fun cbzRoundtripMatchesBetweenZipWriterArchiveReaderAndDesktopZip4j() {
        val tempDir = Files.createTempDirectory("animetail-g4d-zip").toFile()
        try {
            val img1 = File(tempDir, "001_página.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val img2 = File(tempDir, "002_élan.png").apply { writeBytes(byteArrayOf(5, 6, 7, 8, 9)) }
            val comicInfoXml = """
                <?xml version="1.0" encoding="utf-8"?>
                <ComicInfo>
                    <Series>Test Series — 日本語</Series>
                    <Writer>Author Name</Writer>
                    <Summary>UTF-8 summary ✓</Summary>
                    <Genre>Action, Drama</Genre>
                </ComicInfo>
            """.trimIndent()
            val comicInfoFile = File(tempDir, "ComicInfo.xml").apply { writeText(comicInfoXml, Charsets.UTF_8) }

            val zipWriterCbz = File(tempDir, "zipwriter.cbz")
            ZipWriter(zipWriterCbz).use { writer ->
                writer.write(img1)
                writer.write(img2)
                writer.write(comicInfoFile)
            }

            // Mirror DownloadManager.kt:727-741 (zip4j STORE for images, DEFLATE for ComicInfo.xml)
            val zip4jCbz = File(tempDir, "zip4j.cbz")
            Zip4jFile(zip4jCbz).use { zip ->
                zip.addFiles(listOf(img1, img2), ZipParameters().apply { compressionMethod = CompressionMethod.STORE })
                zip.addFile(comicInfoFile, ZipParameters().apply { compressionMethod = CompressionMethod.DEFLATE })
            }

            val entriesFromArchiveReader = ArchiveReader(zipWriterCbz).use { reader ->
                reader.useEntries { seq -> seq.filter { it.isFile }.map { it.name }.toList() }
            }
            val entriesFromJavaZip = ZipFile(zip4jCbz).use { zip ->
                zip.entries().asSequence().filter { !it.isDirectory }.map { it.name }.toList()
            }

            assertEquals(listOf("001_página.jpg", "002_élan.png", "ComicInfo.xml"), entriesFromArchiveReader)
            assertEquals(entriesFromArchiveReader, entriesFromJavaZip)

            // Verify byte-exact ComicInfo.xml roundtrip and UTF-8 filename reading via both readers
            val comicFromArchiveReader = ArchiveReader(zipWriterCbz).use { reader ->
                reader.getInputStream("ComicInfo.xml")!!.bufferedReader(Charsets.UTF_8).readText()
            }
            val comicFromJavaZip = ZipFile(zip4jCbz).use { zip ->
                zip.getInputStream(zip.getEntry("ComicInfo.xml")).bufferedReader(Charsets.UTF_8).readText()
            }
            assertEquals(comicInfoXml, comicFromArchiveReader)
            assertEquals(comicFromArchiveReader, comicFromJavaZip)

            // Verify LocalSources.readLocalChapterPages reads both CBZ archives in identical page order
            val pagesFromZipWriter = LocalSources.readLocalChapterPages(zipWriterCbz.absolutePath)
                .map { (it as LocalMangaPage.ZipPage).entryName }
            val pagesFromZip4j = LocalSources.readLocalChapterPages(zip4jCbz.absolutePath)
                .map { (it as LocalMangaPage.ZipPage).entryName }
            assertEquals(listOf("001_página.jpg", "002_élan.png"), pagesFromZipWriter)
            assertEquals(pagesFromZipWriter, pagesFromZip4j)

            // Verify LocalSources.readComicInfo parses ComicInfo.xml from inside the zip4j CBZ (no loose file)
            val cbzOnlyDir = File(tempDir, "cbz_only").apply { mkdirs() }
            zip4jCbz.copyTo(File(cbzOnlyDir, "ch1.cbz"), overwrite = true)
            val parsedInfo = LocalSources.readComicInfo(cbzOnlyDir)
            assertEquals("Test Series — 日本語", parsedInfo?.series?.value)
            assertEquals("Author Name", parsedInfo?.writer?.value)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // -------------------------------------------------------------------------
    // 2. LocalSource Archive / Format vs LocalSources extension lists
    // -------------------------------------------------------------------------

    @Test
    fun localSourceExtensionsMatchCoreSetAndDocumentExactMissingFormats() {
        val tempDir = Files.createTempDirectory("animetail-g4d-local").toFile()
        try {
            val animeDir = File(tempDir, "anime").apply { mkdirs() }
            val mangaDir = File(tempDir, "manga").apply { mkdirs() }

            val animeCandidateExts = listOf("avi", "flv", "mkv", "mov", "mp4", "webm", "wmv", "torrent", "m3u", "m3u8")
            val archiveSupportedAnime = mutableSetOf<String>()
            animeCandidateExts.forEach { ext ->
                val f = File(animeDir, "ep1.$ext").apply { writeBytes(byteArrayOf(0)) }
                if (ArchiveAnime.isSupported(UniFile(f))) archiveSupportedAnime += ext
            }
            val desktopDetectedAnime = LocalSources.scanLocalEpisodes(animeDir.absolutePath)
                .map { File(it.url).extension.lowercase() }
                .toSet()

            assertEquals(animeCandidateExts.toSet(), archiveSupportedAnime)
            assertEquals(
                setOf("avi", "flv", "mkv", "mov", "mp4", "webm", "wmv", "m3u", "m3u8"),
                desktopDetectedAnime,
            )
            // Only `.torrent` remains excluded: LocalAnimeSource passes local paths directly to libmpv without TorrServer resolution
            assertEquals(
                setOf("torrent"),
                archiveSupportedAnime - desktopDetectedAnime,
            )

            val mangaCandidateExts = listOf("zip", "cbz", "rar", "cbr", "7z", "cb7", "tar", "cbt")
            val archiveSupportedManga = mutableSetOf<String>()
            mangaCandidateExts.forEach { ext ->
                val f = File(mangaDir, "ch1.$ext").apply { writeBytes(byteArrayOf(0)) }
                val uni = UniFile(f)
                if (ArchiveManga.isSupported(uni)) {
                    assertTrue(Format.valueOf(uni) is Format.Archive)
                    archiveSupportedManga += ext
                }
            }
            val desktopDetectedManga = LocalSources.scanLocalChapters(mangaDir.absolutePath)
                .map { File(it.url).extension.lowercase() }
                .toSet()

            assertEquals(mangaCandidateExts.toSet(), archiveSupportedManga)
            assertEquals(setOf("zip", "cbz"), desktopDetectedManga)
            // REAL PARITY GAP: LocalSources.ARCHIVE_EXTENSIONS omits rar/cbr/7z/cb7/tar/cbt supported by ArchiveManga/Format
            assertEquals(
                setOf("rar", "cbr", "7z", "cb7", "tar", "cbt"),
                archiveSupportedManga - desktopDetectedManga,
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // -------------------------------------------------------------------------
    // 3. Torrent bencode / infoHash: TorrentHelpers vs TorrentUtils.parseTorrentBytes
    // -------------------------------------------------------------------------

    @Test
    fun torrentParserMatchesTorrentHelpersOnSingleAndMultiFileInfoHashAndTrackers() {
        val singleFileBytes = buildSingleFileTorrent(
            name = "Episode_01_日本語.mkv",
            length = 123_456_789L,
            announce = "https://tracker.example/announce",
            extraTrackers = listOf("udp://tracker2.example:6969/announce"),
        )
        val helperSingle = TorrentHelpers.parseTorrentDetailsFromTorrentFileContent(ByteArrayInputStream(singleFileBytes))
        val desktopSingle = TorrentUtils.parseTorrentBytes(singleFileBytes)

        assertEquals(helperSingle.hash, desktopSingle.hash)
        assertEquals(helperSingle.title, desktopSingle.title)
        assertEquals(helperSingle.torrentSize, desktopSingle.size)
        assertEquals(helperSingle.trackers.orEmpty().distinct(), desktopSingle.trackers)
        assertEquals(1, desktopSingle.files.size)
        assertEquals(helperSingle.fileStats.orEmpty().first().path, desktopSingle.files.first().path)
        assertEquals(helperSingle.fileStats.orEmpty().first().length, desktopSingle.files.first().size)

        val multiFileBytes = buildMultiFileTorrent(
            name = "Season 1",
            files = listOf(
                listOf("Ep 01.mkv") to 10_000L,
                listOf("Subs", "Ep 01.ass") to 2_500L,
            ),
            announce = "https://tracker.example/announce",
            announceList = listOf(
                listOf("https://tracker.example/announce", "udp://backup.example:6969/announce"),
            ),
        )
        val helperMulti = TorrentHelpers.parseTorrentDetailsFromTorrentFileContent(ByteArrayInputStream(multiFileBytes))
        val desktopMulti = TorrentUtils.parseTorrentBytes(multiFileBytes)

        assertEquals(helperMulti.hash, desktopMulti.hash)
        assertEquals(helperMulti.title, desktopMulti.title)
        assertEquals(helperMulti.torrentSize, desktopMulti.size)
        assertEquals(helperMulti.trackers.orEmpty().distinct(), desktopMulti.trackers)
        assertEquals(
            helperMulti.fileStats.orEmpty().map { it.path to it.length },
            desktopMulti.files.map { it.path to it.size },
        )
        // Documented minor indexing difference: TorrentHelpers uses 1-based FileStats.id; TorrentUtils uses 0-based indexFile
        assertEquals(listOf(1, 2), helperMulti.fileStats.orEmpty().map { it.id })
        assertEquals(listOf(0, 1), desktopMulti.files.map { it.indexFile })
        // Documented deduplication difference: TorrentUtils deduplicates announce + announce-list
        assertEquals(3, helperMulti.trackers.orEmpty().size)
        assertEquals(2, desktopMulti.trackers.size)
    }

    // -------------------------------------------------------------------------
    // 4. Library search AST/lexer/parser: QueryNode vs LibrarySearchEngine
    // -------------------------------------------------------------------------

    @Test
    fun librarySearchEngineMatchesQueryNodeOnCoreSyntaxAndDocumentsMissingFields() {
        val entries = listOf(
            MediaEntry(
                id = 10L,
                mediaType = MediaType.ANIME,
                sourceId = 100L,
                url = "/a1",
                title = "Cowboy Bebop",
                author = "Watanabe",
                genres = listOf("Sci-Fi", "Action"),
                status = MediaStatus.COMPLETED,
                dateAdded = java.time.LocalDate.of(2023, 5, 10)
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
                unreadOrUnseenCount = 0,
                totalCount = 26,
            ),
            MediaEntry(
                id = 20L,
                mediaType = MediaType.ANIME,
                sourceId = 200L,
                url = "/a2",
                title = "Monster",
                author = "Urasawa",
                genres = listOf("Thriller", "Horror"),
                status = MediaStatus.ONGOING,
                dateAdded = java.time.LocalDate.of(2025, 2, 1)
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
                unreadOrUnseenCount = 12,
                totalCount = 74,
                notes = "must watch",
            ),
        )
        val sourceNames = mapOf(100L to "AlphaSrc", 200L to "BetaSrc")
        val sourceLangs = mapOf(100L to "en", 200L to "es")
        fun filter(q: String) = LibrarySearchEngine.filter(
            entries = entries,
            query = q,
            sourceLanguageResolver = { sourceLangs[it.sourceId].orEmpty() },
        ) { sourceNames[it.sourceId].orEmpty() }.map { it.id }

        // Empty query returns everything (QueryNode parses as empty AndNode)
        assertTrue(QueryNode.from("") is AndNode)
        assertEquals(listOf(10L, 20L), filter(""))

        // Quoted string
        assertTrue(QueryNode.from("\"Cowboy Bebop\"") is GeneralQueryNode)
        assertEquals(listOf(10L), filter("\"Cowboy Bebop\""))

        // Negation + field prefix
        val negField = QueryNode.from("-genre:horror")
        assertTrue(negField is FieldQueryNode && negField.field == MangaField.GENRE && negField.negated)
        assertEquals(listOf(10L), filter("-genre:horror"))

        // OR expression
        val orNode = QueryNode.from("author:Watanabe || notes:watch")
        assertTrue(orNode is OrNode)
        assertEquals(listOf(10L, 20L), filter("author:Watanabe || notes:watch"))

        // Numeric comparisons
        val cmpNode = QueryNode.from("unread>5")
        assertTrue(cmpNode is ComparisonQueryNode && cmpNode.field == ComparisonField.UNREAD)
        assertEquals(listOf(20L), filter("unread>5"))
        assertEquals(listOf(10L), filter("total<=26"))

        // Unclosed quote should not throw and should still match prefix text
        assertTrue(QueryNode.from("\"Cowboy") is GeneralQueryNode)
        assertEquals(listOf(10L), filter("\"Cowboy"))

        // Fixed: id, source_id, language, and added (ISO date & epoch ms) now match Android QueryNode semantics.
        assertTrue(QueryNode.from("id=10") is ComparisonQueryNode)
        assertEquals(listOf(10L), filter("id=10"))
        assertTrue(QueryNode.from("source_id:100") is FieldQueryNode)
        assertEquals(listOf(10L), filter("source_id:100"))
        assertTrue(QueryNode.from("language:en") is FieldQueryNode)
        assertEquals(listOf(10L), filter("language:en"))
        assertEquals(listOf(20L), filter("lang:es"))
        assertTrue(QueryNode.from("added>=2024-01-01") is ComparisonQueryNode)
        assertEquals(listOf(20L), filter("added>=2024-01-01"))
        // Accepted gracefully without crashing (MediaEntry does not currently store fetchInterval/nextUpdate)
        assertTrue(QueryNode.from("fi>=1") is ComparisonQueryNode)
        assertEquals(emptyList<Long>(), filter("fi>=1"))
        assertTrue(QueryNode.from("nu>0") is ComparisonQueryNode)
        assertEquals(emptyList<Long>(), filter("nu>0"))

        // Fixed: quoted literal `"title:Cowboy"` is no longer mis-parsed as a title: field filter,
        // while unquoted key + quoted value (`title:"Cowboy Bebop"`) still works as a field filter.
        val androidQuoted = QueryNode.from("\"title:Cowboy\"")
        assertTrue(androidQuoted is GeneralQueryNode)
        assertEquals(emptyList<Long>(), filter("\"title:Cowboy\""))
        assertEquals(listOf(10L), filter("title:\"Cowboy Bebop\""))
    }

    // -------------------------------------------------------------------------
    // 5. Extension store protobuf / JSON: mihon.data.extension.model vs ExtensionRepoService
    // -------------------------------------------------------------------------

    @Test
    fun extensionRepoServiceDecodesNetworkExtensionStoreProtobufAndLegacyJson() {
        val proto = ProtoBuf { encodeDefaults = false }
        val service = ExtensionRepoService(OkHttpClient())

        // Manga protobuf store roundtrip
        val mangaStore = NetworkExtensionStore(
            name = "Manga Store",
            badgeLabel = "MS",
            signingKey = "abc123",
            contact = NetworkExtensionStore.Contact(website = "https://example.com", discord = null),
            extensionList = NetworkExtensionStore.ExtensionList(
                extensions = listOf(
                    NetworkExtensionStore.Extension(
                        name = "Sample Manga Ext",
                        packageName = "eu.kanade.tachiyomi.extension.en.sample",
                        resources = NetworkExtensionStore.Resources(
                            apkUrl = "https://cdn.example/sample.apk",
                            iconUrl = "https://cdn.example/sample.png",
                        ),
                        extensionLib = "1.5",
                        versionCode = 42L,
                        versionName = "1.4.2",
                        contentWarning = NetworkExtensionStore.ContentWarning.NSFW,
                        sources = listOf(
                            NetworkExtensionStore.Source(
                                id = 999L,
                                name = "Sample",
                                language = "en",
                                homeUrl = "https://sample.example",
                                message = "mirror notice",
                            ),
                        ),
                    ),
                ),
            ),
        )
        val decodedManga = service.decodeIndexBytesForTest(
            rawBytes = gzip(proto.encodeToByteArray(mangaStore)),
            url = "https://repo.example/index.pb",
            baseUrl = "https://repo.example",
            mediaType = MediaType.MANGA,
        )
        assertEquals(1, decodedManga.size)
        assertEquals("Sample Manga Ext", decodedManga.first().name)
        assertEquals("eu.kanade.tachiyomi.extension.en.sample", decodedManga.first().pkg)
        assertEquals(42L, decodedManga.first().code)
        assertEquals("1.4.2", decodedManga.first().version)
        assertEquals(1, decodedManga.first().nsfw)
        assertEquals("https://cdn.example/sample.png", decodedManga.first().iconUrl)
        assertEquals("999", decodedManga.first().sources.first().id)

        // Anime protobuf store roundtrip
        val animeStore = NetworkAnimeExtensionStore(
            name = "Anime Store",
            badgeLabel = "AS",
            signingKey = "def456",
            contact = NetworkAnimeExtensionStore.Contact(website = "https://anime.example", discord = "https://discord.gg/x"),
            extensionList = NetworkAnimeExtensionStore.ExtensionList(
                extensions = listOf(
                    NetworkAnimeExtensionStore.Extension(
                        name = "Sample Anime Ext",
                        packageName = "eu.kanade.tachiyomi.animeextension.es.demo",
                        resources = NetworkAnimeExtensionStore.Resources(
                            apkUrl = "https://cdn.example/demo.apk",
                            iconUrl = "https://cdn.example/demo.png",
                        ),
                        extensionLib = "16",
                        versionCode = 7L,
                        versionName = "1.0.7",
                        contentWarning = NetworkAnimeExtensionStore.ContentWarning.SAFE,
                        isTorrent = true,
                        sources = listOf(
                            NetworkAnimeExtensionStore.Source(
                                id = 555L,
                                name = "DemoAnime",
                                language = "es",
                                homeUrl = "https://demo.example",
                            ),
                        ),
                    ),
                ),
            ),
        )
        val decodedAnime = service.decodeIndexBytesForTest(
            rawBytes = proto.encodeToByteArray(animeStore),
            url = "https://anime.example/index.pb",
            baseUrl = "https://anime.example",
            mediaType = MediaType.ANIME,
        )
        assertEquals(1, decodedAnime.size)
        assertEquals("Sample Anime Ext", decodedAnime.first().name)
        assertEquals("es", decodedAnime.first().lang)
        assertEquals(0, decodedAnime.first().nsfw)

        // Legacy repo JSON with index_v2 redirect
        val legacyRepo = NetworkLegacyExtensionRepo(
            indexV2 = "v2/index.pb",
            meta = NetworkLegacyExtensionRepo.Meta(
                name = "Legacy Repo",
                shortName = "LR",
                website = "https://legacy.example",
                signingKeyFingerprint = "001122",
            ),
        )
        var redirectedUrl: String? = null
        val bomPrefix = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val redirectJson = bomPrefix + Json.encodeToString(NetworkLegacyExtensionRepo.serializer(), legacyRepo).toByteArray(Charsets.UTF_8)
        val redirectResult = service.decodeIndexBytesForTest(
            rawBytes = redirectJson,
            url = "https://legacy.example/repo.json",
            baseUrl = "https://legacy.example",
            mediaType = MediaType.MANGA,
            followRedirect = { target ->
                redirectedUrl = target
                decodedManga
            },
        )
        assertEquals("https://legacy.example/v2/index.pb", redirectedUrl)
        assertEquals(decodedManga, redirectResult)

        // Legacy extension JSON array
        // REAL PARITY GAP FOUND: Android's NetworkLegacyExtension.Source.id is Long (emits JSON number `123`),
        // whereas ExtensionRepoService's RemoteSourceInfo.id is String (throws JsonDecodingException unless quoted).
        val legacyExt = listOf(
            NetworkLegacyExtension(
                name = "Legacy Ext",
                pkg = "eu.kanade.tachiyomi.extension.ja.legacy",
                apk = "legacy.apk",
                lang = "ja",
                code = 3L,
                version = "1.0.3",
                nsfw = 0,
                torrent = 0,
                sources = listOf(
                    NetworkLegacyExtension.Source(
                        id = 123L,
                        lang = "ja",
                        name = "LegacySrc",
                        baseUrl = "https://legacysrc.example",
                    ),
                ),
            ),
        )
        val numericIdJson = Json.encodeToString(
            kotlinx.serialization.builtins.ListSerializer(NetworkLegacyExtension.serializer()),
            legacyExt,
        )
        // Both numeric ("id":123, Android NetworkLegacyExtension.Source.id: Long)
        // and string ("id":"123") JSON forms now decode cleanly via FlexibleStringSerializer.
        val decodedNumericLegacy = service.decodeIndexBytesForTest(
            rawBytes = numericIdJson.toByteArray(Charsets.UTF_8),
            url = "https://legacy.example/index.min.json",
            baseUrl = "https://legacy.example",
            mediaType = MediaType.MANGA,
        )
        assertEquals(1, decodedNumericLegacy.size)
        assertEquals("Legacy Ext", decodedNumericLegacy.first().name)
        assertEquals("123", decodedNumericLegacy.first().sources.first().id)

        val stringIdJson = numericIdJson.replace("\"id\":123", "\"id\":\"123\"")
        val decodedLegacy = service.decodeIndexBytesForTest(
            rawBytes = stringIdJson.toByteArray(Charsets.UTF_8),
            url = "https://legacy.example/index.min.json",
            baseUrl = "https://legacy.example",
            mediaType = MediaType.MANGA,
        )
        assertEquals(1, decodedLegacy.size)
        assertEquals("Legacy Ext", decodedLegacy.first().name)
        assertEquals("123", decodedLegacy.first().sources.first().id)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().use { bos ->
        GZIPOutputStream(bos).use { it.write(bytes) }
        bos.toByteArray()
    }

    private fun bDict(vararg entries: Pair<String, BencodeValue>): BencodeValue.Dictionary {
        val map = TreeMap<BencodeValue.ByteString, BencodeValue>()
        entries.forEach { (k, v) -> map[BencodeValue.ByteString.fromUTF8String(k)] = v }
        return BencodeValue.Dictionary(map)
    }

    private fun bStr(s: String) = BencodeValue.ByteString.fromUTF8String(s)

    private fun buildSingleFileTorrent(
        name: String,
        length: Long,
        announce: String,
        extraTrackers: List<String>,
    ): ByteArray {
        val info = bDict(
            "length" to BencodeValue.Integer(length),
            "name" to bStr(name),
            "piece length" to BencodeValue.Integer(16384L),
            "pieces" to BencodeValue.ByteString(ByteArray(20)),
        )
        val root = bDict(
            "announce" to bStr(announce),
            "announce-list" to BencodeValue.List(extraTrackers.map { BencodeValue.List(listOf(bStr(it))) }),
            "info" to info,
        )
        return ByteArrayOutputStream().use { out ->
            BencodeWriter.write(root, out)
            out.toByteArray()
        }
    }

    private fun buildMultiFileTorrent(
        name: String,
        files: List<Pair<List<String>, Long>>,
        announce: String,
        announceList: List<List<String>>,
    ): ByteArray {
        val fileDicts = files.map { (path, len) ->
            bDict(
                "length" to BencodeValue.Integer(len),
                "path" to BencodeValue.List(path.map(::bStr)),
            )
        }
        val info = bDict(
            "files" to BencodeValue.List(fileDicts),
            "name" to bStr(name),
            "piece length" to BencodeValue.Integer(16384L),
            "pieces" to BencodeValue.ByteString(ByteArray(20)),
        )
        val root = bDict(
            "announce" to bStr(announce),
            "announce-list" to BencodeValue.List(announceList.map { tier -> BencodeValue.List(tier.map(::bStr)) }),
            "info" to info,
        )
        return ByteArrayOutputStream().use { out ->
            BencodeWriter.write(root, out)
            out.toByteArray()
        }
    }
}
