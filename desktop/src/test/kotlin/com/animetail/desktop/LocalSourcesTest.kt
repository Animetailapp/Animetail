package com.animetail.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.TappingInvertMode
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.torrentutils.TorrentUtils
import eu.kanade.tachiyomi.ui.reader.viewer.applyTappingInvert
import eu.kanade.tachiyomi.ui.reader.viewer.computeEdgeLuminanceColor
import eu.kanade.tachiyomi.ui.reader.viewer.loadReaderScrollOffset
import eu.kanade.tachiyomi.ui.reader.viewer.resolveSmartFitContentScale
import eu.kanade.tachiyomi.ui.reader.viewer.saveReaderScrollOffset
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.core.metadata.comicinfo.COMIC_INFO_FILE
import tachiyomi.core.metadata.comicinfo.ComicInfo
import tachiyomi.core.metadata.comicinfo.copyFromComicInfo
import tachiyomi.core.metadata.comicinfo.getComicInfo
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LocalSourcesTest {

    @Test
    fun `scans local anime folders and video files`(@TempDir tempDir: File) {
        val animeRoot = File(tempDir, "anime").apply { mkdirs() }
        val series = File(animeRoot, "Dandadan").apply { mkdirs() }
        File(series, "cover.jpg").writeBytes(byteArrayOf(1, 2, 3))
        File(series, "Dandadan - 02.mkv").writeBytes(byteArrayOf(0))
        File(series, "Dandadan - 01.mp4").writeBytes(byteArrayOf(0))

        val entries = LocalSources.scanLocalAnime(animeRoot)
        entries shouldHaveSize 1
        entries.first().title shouldBe "Dandadan"

        val eps = LocalSources.scanLocalEpisodes(series.absolutePath)
        eps shouldHaveSize 2
        eps.first().episodeNumber shouldBe 1.0
        eps.last().episodeNumber shouldBe 2.0
    }

    @Test
    fun `scans local manga folders and cbz archives`(@TempDir tempDir: File) {
        val mangaRoot = File(tempDir, "manga").apply { mkdirs() }
        val titleDir = File(mangaRoot, "Vagabond").apply { mkdirs() }
        val cbz = File(titleDir, "Chapter 1.cbz")
        ZipOutputStream(cbz.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("002.png"))
            zos.write(byteArrayOf(2))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("001.png"))
            zos.write(byteArrayOf(1))
            zos.closeEntry()
        }

        val entries = LocalSources.scanLocalManga(mangaRoot)
        entries shouldHaveSize 1
        entries.first().title shouldBe "Vagabond"

        val chs = LocalSources.scanLocalChapters(titleDir.absolutePath)
        chs shouldHaveSize 1

        val pages = LocalSources.readLocalChapterPages(cbz.absolutePath)
        pages shouldHaveSize 2
        pages.first().shouldBeInstanceOf<LocalMangaPage.ZipPage>()
        (pages.first() as LocalMangaPage.ZipPage).entryName shouldBe "001.png"
    }

    @Test
    fun `parses details json and episode overrides`(@TempDir tempDir: File) {
        val animeRoot = File(tempDir, "anime").apply { mkdirs() }
        val series = File(animeRoot, "folder_name").apply { mkdirs() }
        File(series, "details.json").writeText(
            """
            {
              "title": "Frieren",
              "author": "Kanehito Yamada",
              "artist": "Tsukasa Abe",
              "description": "After the journey ends.",
              "genre": ["Fantasy", "Adventure"],
              "status": "ongoing"
            }
            """.trimIndent(),
        )
        File(series, "ep01.mkv").writeBytes(byteArrayOf(0))
        File(series, "ep02.mkv").writeBytes(byteArrayOf(0))
        File(series, "episodes.json").writeText(
            """
            [
              {
                "file": "ep01.mkv",
                "name": "The Journey's End",
                "episode_number": 1,
                "scanlator": "SubsPlease",
                "summary": "Opening episode",
                "fillermark": true
              }
            ]
            """.trimIndent(),
        )

        val entries = LocalSources.scanLocalAnime(animeRoot, query = "frier")
        entries shouldHaveSize 1
        val entry = entries.first()
        entry.title shouldBe "Frieren"
        entry.author shouldBe "Kanehito Yamada"
        entry.artist shouldBe "Tsukasa Abe"
        entry.description shouldBe "After the journey ends."
        entry.genres shouldBe listOf("Fantasy", "Adventure")
        entry.status shouldBe 1

        val eps = LocalSources.scanLocalEpisodes(series.absolutePath)
        eps shouldHaveSize 2
        eps.first().name shouldBe "The Journey's End"
        eps.first().scanlator shouldBe "SubsPlease"
        eps.first().summary shouldBe "Opening episode"
        eps.first().fillermark shouldBe true
        eps.last().episodeNumber shouldBe 2.0
    }

    @Test
    fun `reads epub pages in spine order`(@TempDir tempDir: File) {
        val epub = File(tempDir, "vol1.epub")
        ZipOutputStream(epub.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write(
                """
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles>
                </container>
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zos.write(
                """
                <package>
                  <manifest>
                    <item id="p1" href="text/p1.xhtml"/>
                    <item id="p2" href="text/p2.xhtml"/>
                    <item id="img_a" href="images/b_first.png"/>
                    <item id="img_b" href="images/a_second.png"/>
                  </manifest>
                  <spine>
                    <itemref idref="p1"/>
                    <itemref idref="p2"/>
                  </spine>
                </package>
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/text/p1.xhtml"))
            zos.write("""<img src="../images/b_first.png"/>""".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/text/p2.xhtml"))
            zos.write("""<img src="../images/a_second.png"/>""".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/images/a_second.png"))
            zos.write(byteArrayOf(2))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/images/b_first.png"))
            zos.write(byteArrayOf(1))
            zos.closeEntry()
        }

        val pages = LocalSources.readLocalChapterPages(epub.absolutePath)
        pages shouldHaveSize 2
        (pages[0] as LocalMangaPage.ZipPage).entryName shouldBe "OEBPS/images/b_first.png"
        (pages[1] as LocalMangaPage.ZipPage).entryName shouldBe "OEBPS/images/a_second.png"
    }

    @Test
    fun `sorts local chapters naturally`(@TempDir tempDir: File) {
        val mangaRoot = File(tempDir, "manga").apply { mkdirs() }
        val series = File(mangaRoot, "Berserk").apply { mkdirs() }
        listOf("Chapter 10.cbz", "Chapter 2.cbz", "Chapter 1.cbz").forEach { name ->
            File(series, name).writeBytes(byteArrayOf(0))
        }

        val chs = LocalSources.scanLocalChapters(series.absolutePath)
        chs.map { it.chapterNumber } shouldBe listOf(1.0, 2.0, 10.0)
    }

    @Test
    fun `persists and revokes extension trust`(@TempDir tempDir: File) {
        val paths = AppPaths(tempDir).apply { ensureDirectories() }
        val dbDir = File(tempDir, "sql").apply { mkdirs() }
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val mgr = ExtensionManager(
            paths = paths,
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            localAnimeDirProvider = { tempDir },
            localMangaDirProvider = { tempDir },
        )

        mgr.isExtensionTrusted("com.example.ext1") shouldBe false
        mgr.trustExtension("com.example.ext1")
        mgr.trustExtension("com.example.ext2")
        mgr.isExtensionTrusted("com.example.ext1") shouldBe true

        mgr.untrustExtension("com.example.ext1")
        mgr.isExtensionTrusted("com.example.ext1") shouldBe false
        mgr.isExtensionTrusted("com.example.ext2") shouldBe true

        val revokedCount = mgr.revokeAllExtensionTrust()
        revokedCount shouldBe 1
        mgr.isExtensionTrusted("com.example.ext2") shouldBe false
        sqlDelight.close()
        extrasStore.close()
    }

    @Test
    fun `parses and round trips ComicInfo xml inside local cbz`(@TempDir tempDir: File) {
        val manga = SManga.create().apply {
            url = "/manga/pluto"
            title = "Pluto"
            author = "Naoki Urasawa"
            artist = "Takashi Nagasaki"
            description = "Sci-fi mystery"
            genre = "Mystery, Sci-Fi"
            status = SManga.COMPLETED
        }
        val xml = manga.getComicInfo().toXml()
        val parsed = ComicInfo.parseXml(xml)!!
        val copied = SManga.create().apply { copyFromComicInfo(parsed) }
        copied.title shouldBe "Pluto"
        copied.author shouldBe "Naoki Urasawa"
        copied.status shouldBe SManga.COMPLETED

        val mangaRoot = File(tempDir, "manga").apply { mkdirs() }
        val series = File(mangaRoot, "pluto_dir").apply { mkdirs() }
        val cbz = File(series, "Vol 1.cbz")
        ZipOutputStream(cbz.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry(COMIC_INFO_FILE))
            zos.write(xml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("001.png"))
            zos.write(byteArrayOf(1))
            zos.closeEntry()
        }
        val scanned = LocalSources.scanLocalManga(mangaRoot)
        scanned shouldHaveSize 1
        scanned.first().title shouldBe "Pluto"
        scanned.first().author shouldBe "Naoki Urasawa"
        scanned.first().status shouldBe SManga.COMPLETED
    }

    @Test
    fun `serializes and deserializes extension filters with FilterSerializer`() {
        val serializer = FilterSerializer()
        val filters = AnimeFilterList(
            object : AnimeFilter.Text("Query", "frieren") {},
            object : AnimeFilter.CheckBox("HD Only", true) {},
            object : AnimeFilter.TriState("Subbed", AnimeFilter.TriState.STATE_INCLUDE) {},
            object : AnimeFilter.Select<String>("Season", arrayOf("Winter", "Spring"), 1) {},
            object : AnimeFilter.Sort("Sort", arrayOf("Title", "Date"), AnimeFilter.Sort.Selection(1, true)) {},
            object : AnimeFilter.AutoComplete("Tags", listOf("Fantasy", "Action"), listOf("Fantasy")) {},
        )
        val json = serializer.serialize(filters)
        val restored = AnimeFilterList(
            object : AnimeFilter.Text("Query", "") {},
            object : AnimeFilter.CheckBox("HD Only", false) {},
            object : AnimeFilter.TriState("Subbed", AnimeFilter.TriState.STATE_IGNORE) {},
            object : AnimeFilter.Select<String>("Season", arrayOf("Winter", "Spring"), 0) {},
            object : AnimeFilter.Sort("Sort", arrayOf("Title", "Date"), null) {},
            object : AnimeFilter.AutoComplete("Tags", listOf("Fantasy", "Action"), emptyList()) {},
        )
        serializer.deserialize(restored, json)
        (restored[0] as AnimeFilter.Text).state shouldBe "frieren"
        (restored[1] as AnimeFilter.CheckBox).state shouldBe true
        (restored[2] as AnimeFilter.TriState).state shouldBe AnimeFilter.TriState.STATE_INCLUDE
        (restored[3] as AnimeFilter.Select<*>).state shouldBe 1
        (restored[4] as AnimeFilter.Sort).state shouldBe AnimeFilter.Sort.Selection(1, true)
        (restored[5] as AnimeFilter.AutoComplete).state shouldBe listOf("Fantasy")
    }

    @Test
    fun `parses bencoded torrent file metadata and builds magnet URI`() {
        fun bStr(s: String) = "${s.toByteArray(Charsets.UTF_8).size}:$s".toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write("d".toByteArray())
        out.write(bStr("announce"))
        out.write(bStr("udp://tracker.example:6969"))
        out.write(bStr("info"))
        out.write("d".toByteArray())
        out.write(bStr("length"))
        out.write("i12345e".toByteArray())
        out.write(bStr("name"))
        out.write(bStr("episode01.mkv"))
        out.write("ee".toByteArray())

        val info = TorrentUtils.parseTorrentBytes(out.toByteArray())
        info.title shouldBe "episode01.mkv"
        info.size shouldBe 12345L
        info.hash.length shouldBe 40
        info.files shouldHaveSize 1
        info.files.first().toMagnetURI() shouldContain "xt=urn:btih:${info.hash}"
    }

    @Test
    fun `smart fit, auto background luminance, tapping invert, and scroll persistence work`(@TempDir tempDir: File) {
        resolveSmartFitContentScale(1600, 900, 800, 1200) shouldBe ContentScale.FillHeight
        resolveSmartFitContentScale(600, 2400, 1200, 800) shouldBe ContentScale.FillWidth
        resolveSmartFitContentScale(1000, 1000, 1000, 1000) shouldBe ContentScale.Fit

        val darkImg = BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB)
        val lightImg = BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB).apply {
            for (x in 0 until 40) for (y in 0 until 40) setRGB(x, y, 0xFFFFFF)
        }
        computeEdgeLuminanceColor(darkImg) shouldBe Color.Black
        computeEdgeLuminanceColor(lightImg) shouldBe Color(0xFFF5F5F5)

        applyTappingInvert(0.2f, 0.3f, TappingInvertMode.NONE) shouldBe (0.2f to 0.3f)
        applyTappingInvert(0.2f, 0.3f, TappingInvertMode.HORIZONTAL) shouldBe (0.8f to 0.3f)
        applyTappingInvert(0.2f, 0.3f, TappingInvertMode.VERTICAL) shouldBe (0.2f to 0.7f)
        applyTappingInvert(0.2f, 0.3f, TappingInvertMode.BOTH) shouldBe (0.8f to 0.7f)

        val store = File(tempDir, "reader_scroll_positions.json")
        saveReaderScrollOffset(store, 42L, 7, 320)
        loadReaderScrollOffset(store, 42L) shouldBe (7 to 320)
    }
}
