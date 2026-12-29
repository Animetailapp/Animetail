package com.animetail.desktop

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.extensions.HosterCache
import com.animetail.desktop.extensions.LocalMangaPage
import com.animetail.desktop.extensions.LocalSources
import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FullParitySuiteTest {

    @Test
    fun `local sources parses details json and epub pages`(@TempDir root: File) {
        val mangaDir = File(root, "SampleManga").apply { mkdirs() }
        File(mangaDir, "details.json").writeText(
            """
            {
              "title": "Parsed EPUB Title",
              "author": "Test Author",
              "artist": "Test Artist",
              "description": "Rich local metadata description",
              "genre": ["Action", "Adventure"],
              "status": "2"
            }
            """.trimIndent(),
            Charsets.UTF_8,
        )

        val epubFile = File(mangaDir, "Chapter 1.epub")
        ZipOutputStream(epubFile.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("OEBPS/images/page_02.png"))
            zos.write(byteArrayOf(2, 3, 4))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/images/page_01.jpg"))
            zos.write(byteArrayOf(1, 2, 3))
            zos.closeEntry()
        }

        val entries = LocalSources.scanLocalManga(root)
        assertEquals(1, entries.size)
        val entry = entries.first()
        assertEquals("Parsed EPUB Title", entry.title)
        assertEquals("Test Author", entry.author)
        assertEquals("Test Artist", entry.artist)
        assertEquals("Rich local metadata description", entry.description)
        assertEquals(listOf("Action", "Adventure"), entry.genres)
        assertEquals(2, entry.status)

        val chapters = LocalSources.scanLocalChapters(mangaDir.absolutePath)
        assertEquals(1, chapters.size)

        val pages = LocalSources.readLocalChapterPages(chapters.first().url)
        assertEquals(2, pages.size)
        assertTrue(pages[0] is LocalMangaPage.ZipPage)
        assertTrue(pages[1] is LocalMangaPage.ZipPage)
        assertTrue((pages[0] as LocalMangaPage.ZipPage).entryName.endsWith("page_01.jpg"))
        assertTrue((pages[1] as LocalMangaPage.ZipPage).entryName.endsWith("page_02.png"))
    }

    @Test
    fun `hoster cache put get ttl size and clear`(@TempDir cacheDir: File) {
        val cache = HosterCache(cacheDir)
        val sourceId = 4242L
        val epUrl = "https://example.invalid/ep/1"
        val t0 = 1_700_000_000_000L
        val videos = listOf(
            Video(
                url = "https://cdn.example.invalid/ep1-1080.m3u8",
                quality = "1080p",
                videoUrl = "https://cdn.example.invalid/ep1-1080.m3u8",
            ),
        )

        assertEquals(0L, cache.sizeBytes(sourceId))
        cache.put(sourceId, epUrl, videos, nowMs = t0)
        assertTrue(cache.sizeBytes(sourceId) > 0L)
        assertEquals(cache.sizeBytes(sourceId), cache.totalSizeBytes())

        val hit = cache.get(sourceId, epUrl, ttlHours = 6, nowMs = t0 + 3_600_000L)
        assertNotNull(hit)
        assertEquals(1, hit!!.size)
        assertEquals("1080p", hit.first().quality)

        val expired = cache.get(sourceId, epUrl, ttlHours = 1, nowMs = t0 + 7_200_000L)
        assertNull(expired)

        cache.put(sourceId, epUrl, videos, nowMs = t0)
        assertTrue(cache.sizeBytes(sourceId) > 0L)
        cache.clearSource(sourceId)
        assertEquals(0L, cache.sizeBytes(sourceId))
        assertEquals(0L, cache.totalSizeBytes())
    }

    @Test
    fun `unified tracker manager registers all 16 trackers`(@TempDir tmpDir: File) {
        val client = OkHttpClient()
        val store = SettingsStore(File(tmpDir, "settings.json"))
        val manager = UnifiedTrackerManager(
            client = client,
            settingsStore = store,
            aniListService = AniListService(client),
            malService = MyAnimeListService(client),
        )

        val expectedIds = setOf(
            TrackerIds.MY_ANIME_LIST,
            TrackerIds.ANILIST,
            TrackerIds.KITSU,
            TrackerIds.SHIKIMORI,
            TrackerIds.BANGUMI,
            TrackerIds.KOMGA,
            TrackerIds.MANGA_UPDATES,
            TrackerIds.KAVITA,
            TrackerIds.SUWAYOMI,
            TrackerIds.SIMKL,
            TrackerIds.TRAKT,
            TrackerIds.JELLYFIN,
            TrackerIds.TMDB,
            TrackerIds.HIKKA,
            TrackerIds.COMICK,
            TrackerIds.MANGA_BAKA,
        )

        assertEquals(16, manager.trackers.size)
        assertEquals(expectedIds, manager.trackers.map { it.id }.toSet())
        expectedIds.forEach { id ->
            assertNotNull(manager.trackerById(id), "Missing tracker id=$id")
        }
    }

    @Test
    fun `backup manager source preferences round trip`(@TempDir tmpDir: File) {
        val db1Dir = File(tmpDir, "db1").apply { mkdirs() }
        val db2Dir = File(tmpDir, "db2").apply { mkdirs() }
        val db1 = AndroidSqlDelightStore(db1Dir)
        val extras1 = DesktopExtrasStore(File(db1Dir, "desktop_extras.db"))
        val db2 = AndroidSqlDelightStore(db2Dir)
        val extras2 = DesktopExtrasStore(File(db2Dir, "desktop_extras.db"))
        val prefsSrc = File(tmpDir, "prefs_src").apply { mkdirs() }
        val prefsDst = File(tmpDir, "prefs_dst").apply { mkdirs() }
        val backupFile = File(tmpDir, "source_prefs.tachibk")

        File(prefsSrc, "source_998877.json").writeText(
            """{"preferred_quality":"1080p","use_sub":"true"}""",
            Charsets.UTF_8,
        )

        try {
            val exportSummary = BackupManager.exportBackup(
                targetFile = backupFile,
                sqlDelight = db1,
                extrasStore = extras1,
                options = BackupOptions(sourcePreferences = true),
                extensionPrefsDir = prefsSrc,
            )
            assertEquals(1, exportSummary.sourcePreferencesExported)

            val preview = BackupManager.inspectBackup(backupFile)
            assertEquals(1, preview.sourcePreferencesCount)

            val importSummary = BackupManager.importBackup(
                file = backupFile,
                sqlDelight = db2,
                extrasStore = extras2,
                options = RestoreOptions(sourcePreferences = true),
                extensionPrefsDir = prefsDst,
            )
            assertEquals(1, importSummary.sourcePreferencesImported)

            val restoredFile = File(prefsDst, "source_998877.json")
            assertTrue(restoredFile.exists())
            val content = restoredFile.readText(Charsets.UTF_8)
            assertTrue(content.contains("1080p"))
            assertTrue(content.contains("use_sub"))
        } finally {
            db1.close()
            extras1.close()
            db2.close()
            extras2.close()
        }
    }
}
