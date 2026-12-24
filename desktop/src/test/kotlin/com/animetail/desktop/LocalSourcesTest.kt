package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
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
        val db = DesktopDatabase(paths.databaseFile)
        val mgr = ExtensionManager(
            paths = paths,
            db = db,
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
        db.close()
    }
}
