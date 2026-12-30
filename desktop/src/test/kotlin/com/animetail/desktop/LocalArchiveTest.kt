package com.animetail.desktop

import com.animetail.desktop.extensions.LocalMangaArchiveReader
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.extensions.UnsupportedArchiveException
import com.hippo.unifile.UniFile
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.source.local.io.ArchiveManga
import tachiyomi.source.local.io.Format
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import javax.imageio.ImageIO

class LocalArchiveTest {

    private fun makePng(rgb: Int): ByteArray {
        val img = BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                img.setRGB(x, y, rgb)
            }
        }
        val out = ByteArrayOutputStream()
        ImageIO.write(img, "png", out)
        return out.toByteArray()
    }

    private fun writeTar(dest: File, entries: Map<String, ByteArray>) {
        TarArchiveOutputStream(FileOutputStream(dest)).use { tar ->
            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
            entries.forEach { (name, bytes) ->
                val entry = TarArchiveEntry(name)
                entry.size = bytes.size.toLong()
                tar.putArchiveEntry(entry)
                tar.write(bytes)
                tar.closeArchiveEntry()
            }
        }
    }

    private fun writeSevenZ(dest: File, entries: Map<String, ByteArray>) {
        SevenZOutputFile(dest).use { sevenZ ->
            entries.forEach { (name, bytes) ->
                val entry = SevenZArchiveEntry().apply {
                    this.name = name
                    this.size = bytes.size.toLong()
                }
                sevenZ.putArchiveEntry(entry)
                sevenZ.write(bytes)
                sevenZ.closeArchiveEntry()
            }
        }
    }

    @Test
    fun `detects all 8 Android manga archive extensions via ArchiveManga and Format`(@TempDir tempDir: File) {
        val exts = listOf("zip", "cbz", "rar", "cbr", "7z", "cb7", "tar", "cbt")
        exts.forEach { ext ->
            val f = File(tempDir, "sample.$ext").apply { writeBytes(byteArrayOf(0)) }
            assertTrue(ArchiveManga.isSupported(UniFile(f)), "Expected ArchiveManga to support .$ext")
            assertTrue(Format.valueOf(UniFile(f)) is Format.Archive, "Expected Format.Archive for .$ext")
            assertTrue(LocalMangaArchiveReader.isSupportedArchive(f), "Expected reader to support .$ext")
        }
        val epub = File(tempDir, "book.epub").apply { writeBytes(byteArrayOf(0)) }
        assertTrue(Format.valueOf(UniFile(epub)) is Format.Epub)
        assertTrue(LocalMangaArchiveReader.isSupportedArchive(epub))
    }

    @Test
    fun `reads real tar and cbt archives with natural sort, ComicInfo and cover extraction`(@TempDir tempDir: File) {
        val mangaRoot = File(tempDir, "manga").apply { mkdirs() }
        val seriesDir = File(mangaRoot, "Vinland Saga").apply { mkdirs() }

        val p1 = makePng(Color.RED.rgb)
        val p2 = makePng(Color.GREEN.rgb)
        val p10 = makePng(Color.BLUE.rgb)
        val coverPng = makePng(Color.YELLOW.rgb)
        val comicInfoXml = """
            <?xml version="1.0"?>
            <ComicInfo>
              <Series>Vinland Saga</Series>
              <Writer>Makoto Yukimura</Writer>
              <Genre>Action, Historical</Genre>
            </ComicInfo>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val tarFile = File(seriesDir, "Chapter 1.tar")
        writeTar(
            tarFile,
            mapOf(
                "10.png" to p10,
                "2.png" to p2,
                "1.png" to p1,
                "cover.png" to coverPng,
                "ComicInfo.xml" to comicInfoXml,
            ),
        )
        val cbtFile = File(seriesDir, "Chapter 2.cbt")
        writeTar(cbtFile, mapOf("page_02.png" to p2, "page_01.png" to p1))

        val entries = LocalSources.scanLocalManga(mangaRoot)
        assertEquals(1, entries.size)
        assertEquals("Vinland Saga", entries.first().title)
        assertEquals("Makoto Yukimura", entries.first().author)
        assertNotNull(entries.first().thumbnailUrl)

        val chapters = LocalSources.scanLocalChapters(seriesDir.absolutePath)
        assertEquals(2, chapters.size)
        assertEquals(1.0, chapters[0].chapterNumber)
        assertEquals(2.0, chapters[1].chapterNumber)

        val tarPages = LocalSources.readLocalChapterPages(tarFile.absolutePath)
        assertEquals(
            listOf("1.png", "2.png", "10.png", "cover.png"),
            tarPages.map { (it as LocalMangaPage.ZipPage).entryName },
        )
        assertArrayEquals(p1, LocalSources.readLocalArchiveEntryBytes(tarFile, "1.png"))
        assertArrayEquals(p10, LocalMangaArchiveReader.openEntryStream(tarFile, "10.png")?.use { it.readBytes() })

        val extractedCover = LocalMangaArchiveReader.extractCoverImage(tarFile, compareBy { it })
        assertNotNull(extractedCover)
        assertEquals("cover.png", extractedCover!!.first)
        assertArrayEquals(coverPng, extractedCover.second)

        val cbtPages = LocalSources.readLocalChapterPages(cbtFile.absolutePath)
        assertEquals(listOf("page_01.png", "page_02.png"), cbtPages.map { (it as LocalMangaPage.ZipPage).entryName })
        assertArrayEquals(p2, LocalSources.readLocalArchiveEntryBytes(cbtFile, "page_02.png"))
    }

    @Test
    fun `reads real 7z and cb7 archives with LZMA2 compression and natural ordering`(@TempDir tempDir: File) {
        val mangaRoot = File(tempDir, "manga").apply { mkdirs() }
        val seriesDir = File(mangaRoot, "Monster").apply { mkdirs() }

        val p1 = makePng(Color.CYAN.rgb)
        val p2 = makePng(Color.MAGENTA.rgb)
        val p10 = makePng(Color.ORANGE.rgb)

        val sevenZFile = File(seriesDir, "Ch 01.7z")
        writeSevenZ(
            sevenZFile,
            mapOf(
                "ch1/page10.png" to p10,
                "ch1/page2.png" to p2,
                "ch1/page1.png" to p1,
                "__MACOSX/._page1.png" to byteArrayOf(9, 9, 9),
            ),
        )
        val cb7File = File(seriesDir, "Ch 02.cb7")
        writeSevenZ(cb7File, mapOf("001.png" to p1, "002.png" to p2))

        val chapters = LocalSources.scanLocalChapters(seriesDir.absolutePath)
        assertEquals(2, chapters.size)

        val pages7z = LocalSources.readLocalChapterPages(sevenZFile.absolutePath)
        assertEquals(
            listOf("ch1/page1.png", "ch1/page2.png", "ch1/page10.png"),
            pages7z.map { (it as LocalMangaPage.ZipPage).entryName },
        )
        assertArrayEquals(p1, LocalSources.readLocalArchiveEntryBytes(sevenZFile, "ch1/page1.png"))
        assertArrayEquals(p10, LocalSources.readLocalArchiveEntryBytes(sevenZFile, "ch1/page10.png"))

        val pagesCb7 = LocalSources.readLocalChapterPages(cb7File.absolutePath)
        assertEquals(listOf("001.png", "002.png"), pagesCb7.map { (it as LocalMangaPage.ZipPage).entryName })
        assertArrayEquals(p2, LocalSources.readLocalArchiveEntryBytes(cb7File, "002.png"))
    }

    @Test
    fun `detects rar and cbr, flags RAR5 clearly and degrades gracefully on corrupt rar`(@TempDir tempDir: File) {
        val rar5File = File(tempDir, "volume1.cbr").apply {
            writeBytes(byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0x00, 0x00, 0x00))
        }
        assertTrue(LocalMangaArchiveReader.isSupportedArchive(rar5File))
        assertTrue(LocalMangaArchiveReader.isRar5(rar5File))
        val rar5Ex = assertThrows(UnsupportedArchiveException::class.java) {
            LocalMangaArchiveReader.listEntries(rar5File)
        }
        assertTrue(rar5Ex.message.orEmpty().contains("RAR5"))
        // LocalSources degrades gracefully (returns empty list instead of crashing reader)
        assertTrue(LocalSources.readLocalChapterPages(rar5File.absolutePath).isEmpty())

        val corruptRar = File(tempDir, "corrupt.rar").apply {
            writeBytes(byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00, 0x01, 0x02))
        }
        assertFalse(LocalMangaArchiveReader.isRar5(corruptRar))
        val corruptEntries = runCatching { LocalMangaArchiveReader.listEntries(corruptRar) }
        assertTrue(corruptEntries.isFailure || corruptEntries.getOrNull().isNullOrEmpty())
        assertTrue(LocalSources.readLocalChapterPages(corruptRar.absolutePath).isEmpty())
    }
}
