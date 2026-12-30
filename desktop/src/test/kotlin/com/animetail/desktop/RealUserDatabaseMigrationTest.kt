package com.animetail.desktop

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.sql.Connection
import java.sql.DriverManager

/**
 * Verifies lossless, idempotent migration from a legacy `animetail.db` SQLite file into
 * Android's real SQLDelight databases (`tachiyomi.animedb` + `tachiyomi.db`) and
 * `DesktopExtrasStore` (`desktop_extras.db`) with ZERO `DesktopDatabase` references.
 */
class RealUserDatabaseMigrationTest {

    @Test
    fun migratesRichSyntheticLegacySqliteDatabaseLosslesslyAndIdempotently() {
        val tempRoot = Files.createTempDirectory("animetail-synthetic-legacy-mig").toFile()
        val legacyDbFile = File(tempRoot, "animetail.db")
        val targetDir = File(tempRoot, "migrated")
        try {
            createRichLegacyFixture(legacyDbFile)

            val sqlDelight = AndroidSqlDelightStore(targetDir)
            val extrasStore = DesktopExtrasStore(File(targetDir, "desktop_extras.db"))
            try {
                val report = sqlDelight.migrateFromLegacySqliteFile(legacyDbFile, extrasStore)
                assertTrue(report.migrated)
                assertNotNull(report.backupFile)
                assertTrue(report.backupFile!!.exists())

                // Entries (anime + manga) & extras
                val animeEntries = sqlDelight.getAllEntries(MediaType.ANIME, extrasStore)
                val mangaEntries = sqlDelight.getAllEntries(MediaType.MANGA, extrasStore)
                assertEquals(2, animeEntries.size)
                assertEquals(2, mangaEntries.size)

                val bebop = animeEntries.first { it.url == "/anime/bebop" }
                assertEquals("Cowboy Bebop", bebop.title)
                assertEquals("Cowboy Bebop (Remastered)", bebop.customTitle)
                assertEquals("Classic space western", bebop.notes)
                assertEquals("https://example.invalid/bebop-bg.jpg", bebop.backgroundUrl)
                assertEquals("ja", bebop.audioLanguage)
                assertEquals(85, bebop.skipIntroLength)
                assertEquals(listOf("Sci-Fi", "Noir"), bebop.customGenres)
                assertTrue(bebop.favorite)

                val berserk = mangaEntries.first { it.url == "/manga/berserk" }
                assertEquals("Berserk", berserk.title)
                assertEquals("Berserk Deluxe", berserk.customTitle)
                assertEquals("Golden Age arc", berserk.notes)
                assertTrue(berserk.favorite)

                // Episodes & chapters
                val bebopEps = sqlDelight.getEpisodesByAnimeId(bebop.id)
                assertEquals(2, bebopEps.size)
                val ep1 = bebopEps.first { it.url == "/ep/1" }
                assertTrue(ep1.seen)
                assertTrue(ep1.bookmark)
                assertEquals(1420L, ep1.last_second_seen)
                assertEquals(1440L, ep1.total_seconds)
                val ep2 = bebopEps.first { it.url == "/ep/2" }
                assertTrue(ep2.fillermark)

                val berserkChs = sqlDelight.getChaptersByMangaId(berserk.id)
                assertEquals(2, berserkChs.size)
                val ch1 = berserkChs.first { it.remote_url == "/ch/1" }
                assertTrue(ch1.user_read)
                assertEquals(42L, ch1.user_last_page_read)
                assertEquals("DarkHorse", ch1.remote_scanlator)

                // Categories & entry-category links (Android pre-seeds default category id=0)
                val animeCats = sqlDelight.getCategories(MediaType.ANIME).filter { it.id > 0L }
                val mangaCats = sqlDelight.getCategories(MediaType.MANGA).filter { it.id > 0L }
                assertEquals(2, animeCats.size)
                assertEquals(1, mangaCats.size)
                assertEquals(2, sqlDelight.getCategoryIdsForEntry(MediaType.ANIME, bebop.id).size)
                assertEquals(1, sqlDelight.getCategoryIdsForEntry(MediaType.MANGA, berserk.id).size)

                // History & tracks
                val history = sqlDelight.getHistory(mediaType = null, limit = 50, extrasStore = extrasStore)
                assertEquals(2, history.size)
                assertEquals(1, sqlDelight.getTracksByEntryId(MediaType.ANIME, bebop.id).size)
                assertEquals(1, sqlDelight.getTracksByEntryId(MediaType.MANGA, berserk.id).size)
                assertEquals(9.5, sqlDelight.getTracksByEntryId(MediaType.ANIME, bebop.id).first().score, 0.001)

                // Extension repos (incl. disabled flag via DesktopExtrasStore)
                val repos = sqlDelight.getExtensionRepos(extrasStore = extrasStore)
                assertEquals(2, repos.size)
                assertTrue(repos.first { it.baseUrl == "https://repo-enabled.invalid" }.enabled)
                assertFalse(repos.first { it.baseUrl == "https://repo-disabled.invalid" }.enabled)

                // Custom buttons (pre-seeded "+85 s" deduplicated + custom button migrated)
                val buttons = sqlDelight.getCustomButtons()
                assertTrue(buttons.any { it.name == "+85 s" })
                assertTrue(buttons.any { it.name == "Toggle Anime4K" && it.content == "cycle glsl-shaders" })

                // DesktopExtrasStore tables (installed extensions, update errors, feed items, download queue, airing)
                assertEquals(2, extrasStore.getInstalledExtensions().size)
                assertEquals(1, extrasStore.getLibraryUpdateErrors().size)
                assertEquals(2, extrasStore.getFeedItems().size)
                assertEquals(1, extrasStore.getDownloadQueue().size)
                val bebopExtras = extrasStore.getEntryExtras(MediaType.ANIME, 100L, "/anime/bebop")
                assertNotNull(bebopExtras)
                assertEquals(14, bebopExtras!!.nextAiringEpisode)
                assertEquals(1_750_000_000L, bebopExtras.nextAiringTime)

                // Strict idempotency: running a second time must be a no-op with identical counts
                val secondReport = sqlDelight.migrateFromLegacySqliteFile(legacyDbFile, extrasStore)
                assertFalse(secondReport.migrated)
                assertEquals(2, sqlDelight.getAllAnimeRows().size)
                assertEquals(2, sqlDelight.getAllMangaRows().size)
                assertEquals(2, sqlDelight.getEpisodesByAnimeId(bebop.id).size)
                assertEquals(2, sqlDelight.getChaptersByMangaId(berserk.id).size)
                assertEquals(2, sqlDelight.getCategories(MediaType.ANIME).filter { it.id > 0L }.size)
                assertEquals(1, sqlDelight.getCategories(MediaType.MANGA).filter { it.id > 0L }.size)
                assertEquals(2, sqlDelight.getHistory(null, 50, extrasStore).size)
                assertEquals(1, sqlDelight.getTracksByEntryId(MediaType.ANIME, bebop.id).size)
                assertEquals(1, sqlDelight.getTracksByEntryId(MediaType.MANGA, berserk.id).size)
                assertEquals(2, sqlDelight.getExtensionRepos(extrasStore = extrasStore).size)
                assertEquals(buttons.size, sqlDelight.getCustomButtons().size)
                assertEquals(2, extrasStore.getInstalledExtensions().size)
                assertEquals(1, extrasStore.getLibraryUpdateErrors().size)
                assertEquals(2, extrasStore.getFeedItems().size)
                assertEquals(1, extrasStore.getDownloadQueue().size)
            } finally {
                sqlDelight.close()
                extrasStore.close()
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun migratesReadOnlyCopyOfLiveUserAnimetailDbLosslesslyAndIdempotently() {
        val localAppData = System.getenv("LOCALAPPDATA")
        val liveDb = if (!localAppData.isNullOrBlank()) File(localAppData, "Animetail/animetail.db") else null
        assumeTrue(
            liveDb != null && liveDb.exists() && liveDb.length() > 0L,
            "No live %LOCALAPPDATA%\\Animetail\\animetail.db",
        )

        val tempRoot = Files.createTempDirectory("animetail-live-user-mig").toFile()
        val copiedDb = File(tempRoot, "animetail.db")
        val targetDir = File(tempRoot, "migrated")
        try {
            // Strictly read-only copy of the user's live DB (and companion WAL/SHM if present)
            liveDb!!.copyTo(copiedDb, overwrite = true)
            File(liveDb.parentFile, "${liveDb.name}-wal").takeIf { it.exists() }
                ?.copyTo(File(tempRoot, "${copiedDb.name}-wal"), overwrite = true)
            File(liveDb.parentFile, "${liveDb.name}-shm").takeIf { it.exists() }
                ?.copyTo(File(tempRoot, "${copiedDb.name}-shm"), overwrite = true)

            val expected = inspectLegacySqlite(copiedDb)

            val sqlDelight = AndroidSqlDelightStore(targetDir)
            val extrasStore = DesktopExtrasStore(File(targetDir, "desktop_extras.db"))
            try {
                val report = sqlDelight.migrateFromLegacySqliteFile(copiedDb, extrasStore)
                assertTrue(report.migrated)
                assertNotNull(report.backupFile)
                assertTrue(report.backupFile!!.exists())

                // Exact table counts between legacy snapshot and migrated SQLDelight + DesktopExtrasStore
                val animeRows = sqlDelight.getAllAnimeRows()
                val mangaRows = sqlDelight.getAllMangaRows()
                assertEquals(expected.animeCount, animeRows.size)
                assertEquals(expected.mangaCount, mangaRows.size)

                val migratedEpisodeCount = if (animeRows.isEmpty()) {
                    0
                } else {
                    sqlDelight.getEpisodesByAnimeIds(animeRows.map { it._id }).values.sumOf { it.size }
                }
                val migratedChapterCount = if (mangaRows.isEmpty()) {
                    0
                } else {
                    sqlDelight.getChaptersByMangaIds(mangaRows.map { it.id }).values.sumOf { it.size }
                }
                assertEquals(expected.episodeCount, migratedEpisodeCount)
                assertEquals(expected.chapterCount, migratedChapterCount)

                val migratedAnimeCats = sqlDelight.getCategories(MediaType.ANIME).filter { it.id > 0L }
                val migratedMangaCats = sqlDelight.getCategories(MediaType.MANGA).filter { it.id > 0L }
                assertEquals(expected.animeCategoryCount, migratedAnimeCats.size)
                assertEquals(expected.mangaCategoryCount, migratedMangaCats.size)

                val migratedAnimeCatLinks = if (animeRows.isEmpty()) {
                    0
                } else {
                    sqlDelight.getCategoryIdsByEntryIds(
                        MediaType.ANIME,
                        animeRows.map {
                            it._id
                        },
                    ).values.sumOf { it.size }
                }
                val migratedMangaCatLinks = if (mangaRows.isEmpty()) {
                    0
                } else {
                    sqlDelight.getCategoryIdsByEntryIds(
                        MediaType.MANGA,
                        mangaRows.map {
                            it.id
                        },
                    ).values.sumOf { it.size }
                }
                assertEquals(expected.entryCategoryLinkCount, migratedAnimeCatLinks + migratedMangaCatLinks)

                val migratedHistoryCount = sqlDelight.getHistory(null, Int.MAX_VALUE, extrasStore).size
                assertEquals(expected.historyCount, migratedHistoryCount)

                val migratedTrackCount = sqlDelight.getAllAnimeTracks().size + sqlDelight.getAllMangaTracks().size
                assertEquals(expected.trackCount, migratedTrackCount)

                val migratedRepos = sqlDelight.getExtensionRepos(extrasStore = extrasStore)
                assertEquals(expected.distinctRepoBaseUrlCount, migratedRepos.size)
                assertEquals(expected.disabledRepoBaseUrls, extrasStore.getDisabledExtensionRepoUrls())

                val migratedButtonNames = sqlDelight.getCustomButtons().map { it.name }.toSet()
                expected.customButtonNames.forEach { name ->
                    assertTrue(name in migratedButtonNames, "Missing migrated custom button: $name")
                }

                assertEquals(expected.installedExtensionsCount, extrasStore.getInstalledExtensions().size)
                assertEquals(expected.libraryUpdateErrorsCount, extrasStore.getLibraryUpdateErrors().size)
                assertEquals(expected.feedItemsCount, extrasStore.getFeedItems().size)
                assertEquals(expected.downloadQueueCount, extrasStore.getDownloadQueue().size)

                // Sample field parity on migrated anime & manga entries (incl. notes & custom overrides)
                expected.sampleAnime?.let { sample ->
                    val migrated = sqlDelight.getAllEntries(MediaType.ANIME, extrasStore)
                        .firstOrNull { it.sourceId == sample.sourceId && it.url == sample.url }
                    assertNotNull(migrated, "Sample anime missing after migration: ${sample.title}")
                    assertEquals(sample.title, migrated!!.title)
                    assertEquals(sample.notes, migrated.notes)
                    assertEquals(sample.customTitle, migrated.customTitle)
                    assertEquals(sample.backgroundUrl, migrated.backgroundUrl)
                }
                expected.sampleManga?.let { sample ->
                    val migrated = sqlDelight.getAllEntries(MediaType.MANGA, extrasStore)
                        .firstOrNull { it.sourceId == sample.sourceId && it.url == sample.url }
                    assertNotNull(migrated, "Sample manga missing after migration: ${sample.title}")
                    assertEquals(sample.title, migrated!!.title)
                    assertEquals(sample.notes, migrated.notes)
                    assertEquals(sample.customTitle, migrated.customTitle)
                }

                // Strict idempotency: second run must NOT duplicate or wipe any rows
                val secondReport = sqlDelight.migrateFromLegacySqliteFile(copiedDb, extrasStore)
                assertFalse(secondReport.migrated)
                assertEquals(expected.animeCount, sqlDelight.getAllAnimeRows().size)
                assertEquals(expected.mangaCount, sqlDelight.getAllMangaRows().size)
                assertEquals(
                    expected.trackCount,
                    sqlDelight.getAllAnimeTracks().size + sqlDelight.getAllMangaTracks().size,
                )
                assertEquals(expected.installedExtensionsCount, extrasStore.getInstalledExtensions().size)
                assertEquals(expected.feedItemsCount, extrasStore.getFeedItems().size)
                assertEquals(expected.downloadQueueCount, extrasStore.getDownloadQueue().size)
                assertEquals(expected.libraryUpdateErrorsCount, extrasStore.getLibraryUpdateErrors().size)
            } finally {
                sqlDelight.close()
                extrasStore.close()
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private data class SampleEntry(
        val sourceId: Long,
        val url: String,
        val title: String,
        val notes: String,
        val customTitle: String?,
        val backgroundUrl: String?,
    )

    private data class LegacySnapshot(
        val animeCount: Int,
        val mangaCount: Int,
        val episodeCount: Int,
        val chapterCount: Int,
        val animeCategoryCount: Int,
        val mangaCategoryCount: Int,
        val entryCategoryLinkCount: Int,
        val historyCount: Int,
        val trackCount: Int,
        val distinctRepoBaseUrlCount: Int,
        val disabledRepoBaseUrls: Set<String>,
        val customButtonNames: Set<String>,
        val installedExtensionsCount: Int,
        val libraryUpdateErrorsCount: Int,
        val feedItemsCount: Int,
        val downloadQueueCount: Int,
        val sampleAnime: SampleEntry?,
        val sampleManga: SampleEntry?,
    )

    private fun inspectLegacySqlite(file: File): LegacySnapshot {
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            val tables = mutableSetOf<String>()
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT name FROM sqlite_master WHERE type='table'").use { rs ->
                    while (rs.next()) tables.add(rs.getString(1))
                }
            }
            fun has(table: String) = table in tables
            fun countSql(sql: String): Int = conn.createStatement().use { st ->
                st.executeQuery(sql).use { rs -> if (rs.next()) rs.getInt(1) else 0 }
            }

            val animeCount = if (has(
                    "media_entries",
                )
            ) {
                countSql("SELECT COUNT(*) FROM media_entries WHERE media_type='ANIME'")
            } else {
                0
            }
            val mangaCount = if (has(
                    "media_entries",
                )
            ) {
                countSql("SELECT COUNT(*) FROM media_entries WHERE media_type='MANGA'")
            } else {
                0
            }
            val episodeCount = if (has("episodes") && has("media_entries")) {
                countSql(
                    "SELECT COUNT(*) FROM episodes e JOIN media_entries m ON m.id=e.anime_id WHERE m.media_type='ANIME'",
                )
            } else {
                0
            }
            val chapterCount = if (has("chapters") && has("media_entries")) {
                countSql(
                    "SELECT COUNT(*) FROM chapters c JOIN media_entries m ON m.id=c.manga_id WHERE m.media_type='MANGA'",
                )
            } else {
                0
            }
            val animeCatCount = if (has(
                    "categories",
                )
            ) {
                countSql("SELECT COUNT(DISTINCT name) FROM categories WHERE media_type='ANIME'")
            } else {
                0
            }
            val mangaCatCount = if (has(
                    "categories",
                )
            ) {
                countSql("SELECT COUNT(DISTINCT name) FROM categories WHERE media_type='MANGA'")
            } else {
                0
            }
            val linkCount = if (has("entry_categories") && has("media_entries") && has("categories")) {
                countSql(
                    """
                    SELECT COUNT(*) FROM entry_categories ec
                    JOIN media_entries m ON m.id = ec.entry_id
                    JOIN categories c ON c.id = ec.category_id AND c.media_type = m.media_type
                    """.trimIndent(),
                )
            } else {
                0
            }
            val historyCount = if (has("history")) {
                val ah = if (has("episodes") && has("media_entries")) {
                    countSql(
                        """
                        SELECT COUNT(*) FROM history h
                        JOIN episodes e ON e.id = h.item_id
                        JOIN media_entries m ON m.id = e.anime_id AND m.media_type = 'ANIME'
                        WHERE h.media_type = 'ANIME' AND h.last_read_at > 0
                        """.trimIndent(),
                    )
                } else {
                    0
                }
                val mh = if (has("chapters") && has("media_entries")) {
                    countSql(
                        """
                        SELECT COUNT(*) FROM history h
                        JOIN chapters c ON c.id = h.item_id
                        JOIN media_entries m ON m.id = c.manga_id AND m.media_type = 'MANGA'
                        WHERE h.media_type = 'MANGA' AND h.last_read_at > 0
                        """.trimIndent(),
                    )
                } else {
                    0
                }
                ah + mh
            } else {
                0
            }
            val trackCount = if (has("tracks") && has("media_entries")) {
                countSql(
                    "SELECT COUNT(*) FROM tracks t JOIN media_entries m ON m.id = t.entry_id AND m.media_type = t.media_type",
                )
            } else {
                0
            }
            val distinctRepos = if (has(
                    "extension_repos",
                )
            ) {
                countSql("SELECT COUNT(DISTINCT base_url) FROM extension_repos")
            } else {
                0
            }
            val disabledRepos = if (has("extension_repos")) {
                runCatching {
                    conn.createStatement().use { st ->
                        st.executeQuery("SELECT base_url FROM extension_repos WHERE enabled = 0").use { rs ->
                            buildSet { while (rs.next()) rs.getString(1)?.let { add(it) } }
                        }
                    }
                }.getOrDefault(emptySet())
            } else {
                emptySet()
            }
            val buttonNames = if (has("custom_buttons")) {
                conn.createStatement().use { st ->
                    st.executeQuery("SELECT name FROM custom_buttons").use { rs ->
                        buildSet { while (rs.next()) rs.getString(1)?.let { add(it) } }
                    }
                }
            } else {
                emptySet()
            }
            val installedCount = if (has(
                    "installed_extensions",
                )
            ) {
                countSql("SELECT COUNT(*) FROM installed_extensions")
            } else {
                0
            }
            val errorsCount = if (has(
                    "library_update_errors",
                )
            ) {
                countSql("SELECT COUNT(*) FROM library_update_errors")
            } else {
                0
            }
            val feedCount = if (has("feed_items")) countSql("SELECT COUNT(*) FROM feed_items") else 0
            val dlCount = if (has("download_queue")) countSql("SELECT COUNT(*) FROM download_queue") else 0

            val sampleAnime = if (has("media_entries")) readSampleEntry(conn, "ANIME") else null
            val sampleManga = if (has("media_entries")) readSampleEntry(conn, "MANGA") else null

            return LegacySnapshot(
                animeCount = animeCount,
                mangaCount = mangaCount,
                episodeCount = episodeCount,
                chapterCount = chapterCount,
                animeCategoryCount = animeCatCount,
                mangaCategoryCount = mangaCatCount,
                entryCategoryLinkCount = linkCount,
                historyCount = historyCount,
                trackCount = trackCount,
                distinctRepoBaseUrlCount = distinctRepos,
                disabledRepoBaseUrls = disabledRepos,
                customButtonNames = buttonNames,
                installedExtensionsCount = installedCount,
                libraryUpdateErrorsCount = errorsCount,
                feedItemsCount = feedCount,
                downloadQueueCount = dlCount,
                sampleAnime = sampleAnime,
                sampleManga = sampleManga,
            )
        }
    }

    private fun readSampleEntry(conn: Connection, mediaType: String): SampleEntry? {
        return conn.prepareStatement(
            "SELECT * FROM media_entries WHERE media_type = ? ORDER BY favorite DESC, id ASC LIMIT 1",
        ).use { ps ->
            ps.setString(1, mediaType)
            ps.executeQuery().use { rs ->
                if (!rs.next()) return@use null
                val meta = rs.metaData
                val cols = (1..meta.columnCount).mapTo(hashSetOf()) { meta.getColumnName(it) }
                SampleEntry(
                    sourceId = rs.getLong("source_id"),
                    url = rs.getString("url"),
                    title = rs.getString("title") ?: "",
                    notes = if ("notes" in cols) rs.getString("notes") ?: "" else "",
                    customTitle = if ("custom_title" in cols) rs.getString("custom_title") else null,
                    backgroundUrl = if ("background_url" in cols) rs.getString("background_url") else null,
                )
            }
        }
    }

    private fun createRichLegacyFixture(file: File) {
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE media_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        source_id INTEGER NOT NULL,
                        url TEXT NOT NULL,
                        title TEXT NOT NULL,
                        artist TEXT,
                        author TEXT,
                        description TEXT,
                        genres_json TEXT NOT NULL DEFAULT '[]',
                        status INTEGER NOT NULL DEFAULT 0,
                        thumbnail_url TEXT,
                        background_url TEXT,
                        favorite INTEGER NOT NULL DEFAULT 0,
                        date_added INTEGER NOT NULL DEFAULT 0,
                        last_modified_at INTEGER NOT NULL DEFAULT 0,
                        initialized INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT '',
                        custom_title TEXT,
                        custom_author TEXT,
                        custom_artist TEXT,
                        custom_description TEXT,
                        custom_genres_json TEXT,
                        custom_cover_path TEXT,
                        custom_background_path TEXT,
                        fetch_type TEXT NOT NULL DEFAULT 'EPISODES',
                        parent_id INTEGER,
                        season_number REAL NOT NULL DEFAULT -1.0,
                        skip_intro_length INTEGER NOT NULL DEFAULT 0,
                        audio_language TEXT NOT NULL DEFAULT '',
                        last_updated_at INTEGER NOT NULL DEFAULT 0,
                        next_airing_episode INTEGER NOT NULL DEFAULT 0,
                        next_airing_time INTEGER NOT NULL DEFAULT 0,
                        viewer_flags INTEGER NOT NULL DEFAULT 0,
                        update_strategy INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE episodes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        anime_id INTEGER NOT NULL,
                        url TEXT NOT NULL,
                        name TEXT NOT NULL,
                        episode_number REAL NOT NULL DEFAULT -1.0,
                        scanlator TEXT,
                        summary TEXT,
                        preview_url TEXT,
                        seen INTEGER NOT NULL DEFAULT 0,
                        bookmark INTEGER NOT NULL DEFAULT 0,
                        fillermark INTEGER NOT NULL DEFAULT 0,
                        last_second_seen INTEGER NOT NULL DEFAULT 0,
                        total_seconds INTEGER NOT NULL DEFAULT 0,
                        date_fetch INTEGER NOT NULL DEFAULT 0,
                        date_upload INTEGER NOT NULL DEFAULT 0,
                        date_upload_override INTEGER NOT NULL DEFAULT 0,
                        source_order INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE chapters (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        manga_id INTEGER NOT NULL,
                        url TEXT NOT NULL,
                        name TEXT NOT NULL,
                        chapter_number REAL NOT NULL DEFAULT -1.0,
                        scanlator TEXT,
                        read INTEGER NOT NULL DEFAULT 0,
                        bookmark INTEGER NOT NULL DEFAULT 0,
                        last_page_read INTEGER NOT NULL DEFAULT 0,
                        date_fetch INTEGER NOT NULL DEFAULT 0,
                        date_upload INTEGER NOT NULL DEFAULT 0,
                        date_upload_override INTEGER NOT NULL DEFAULT 0,
                        source_order INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        name TEXT NOT NULL,
                        sort_order INTEGER NOT NULL DEFAULT 0,
                        flags INTEGER NOT NULL DEFAULT 0,
                        hidden INTEGER NOT NULL DEFAULT 0,
                        secret INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE entry_categories (
                        entry_id INTEGER NOT NULL,
                        category_id INTEGER NOT NULL,
                        PRIMARY KEY(entry_id, category_id)
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        entry_id INTEGER NOT NULL,
                        item_id INTEGER NOT NULL,
                        last_read_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE tracks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        entry_id INTEGER NOT NULL,
                        tracker_id INTEGER NOT NULL,
                        remote_id INTEGER NOT NULL,
                        library_id INTEGER,
                        title TEXT NOT NULL,
                        progress REAL NOT NULL DEFAULT 0.0,
                        total_count INTEGER NOT NULL DEFAULT 0,
                        status INTEGER NOT NULL DEFAULT 0,
                        score REAL NOT NULL DEFAULT 0.0,
                        remote_url TEXT NOT NULL DEFAULT '',
                        start_date INTEGER NOT NULL DEFAULT 0,
                        finish_date INTEGER NOT NULL DEFAULT 0,
                        is_private INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE extension_repos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        name TEXT NOT NULL,
                        base_url TEXT NOT NULL,
                        index_url TEXT NOT NULL,
                        last_synced_at INTEGER NOT NULL DEFAULT 0,
                        enabled INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE installed_extensions (
                        pkg_name TEXT NOT NULL,
                        media_type TEXT NOT NULL,
                        name TEXT NOT NULL,
                        version_name TEXT NOT NULL,
                        version_code INTEGER NOT NULL,
                        lang TEXT NOT NULL,
                        nsfw INTEGER NOT NULL DEFAULT 0,
                        apk_path TEXT NOT NULL,
                        icon_url TEXT,
                        PRIMARY KEY(pkg_name, media_type)
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE library_update_errors (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        entry_id INTEGER NOT NULL,
                        entry_title TEXT NOT NULL,
                        media_type TEXT NOT NULL,
                        source_id INTEGER NOT NULL,
                        message TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE feed_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        media_type TEXT NOT NULL,
                        source_id INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        query TEXT NOT NULL DEFAULT '',
                        filters_json TEXT NOT NULL DEFAULT '{}',
                        global INTEGER NOT NULL DEFAULT 0,
                        sort_order INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE download_queue (
                        id TEXT PRIMARY KEY,
                        media_type TEXT NOT NULL,
                        entry_id INTEGER NOT NULL,
                        item_id INTEGER NOT NULL,
                        entry_title TEXT NOT NULL,
                        item_name TEXT NOT NULL,
                        source_id INTEGER NOT NULL,
                        item_url TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'QUEUED',
                        progress INTEGER NOT NULL DEFAULT 0,
                        total INTEGER NOT NULL DEFAULT 0,
                        error TEXT,
                        file_path TEXT,
                        created_at INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    CREATE TABLE custom_buttons (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        is_favorite INTEGER NOT NULL DEFAULT 0,
                        sort_index INTEGER NOT NULL DEFAULT 0,
                        content TEXT NOT NULL DEFAULT '',
                        long_press_content TEXT NOT NULL DEFAULT '',
                        on_startup TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent(),
                )

                // Seed rich entries
                st.execute(
                    """
                    INSERT INTO media_entries (
                        id, media_type, source_id, url, title, author, genres_json, status, thumbnail_url,
                        background_url, favorite, date_added, last_modified_at, initialized, notes,
                        custom_title, custom_genres_json, skip_intro_length, audio_language,
                        next_airing_episode, next_airing_time
                    ) VALUES (
                        1, 'ANIME', 100, '/anime/bebop', 'Cowboy Bebop', 'Sunrise', '["Action"]', 2,
                        'https://example.invalid/bebop.jpg', 'https://example.invalid/bebop-bg.jpg',
                        1, 1700000000000, 1700000001000, 1, 'Classic space western',
                        'Cowboy Bebop (Remastered)', '["Sci-Fi","Noir"]', 85, 'ja', 14, 1750000000
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO media_entries (
                        id, media_type, source_id, url, title, favorite, date_added, initialized
                    ) VALUES (2, 'ANIME', 100, '/anime/trigun', 'Trigun', 0, 1700000002000, 1)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO media_entries (
                        id, media_type, source_id, url, title, author, genres_json, status, favorite,
                        date_added, initialized, notes, custom_title, update_strategy
                    ) VALUES (
                        3, 'MANGA', 200, '/manga/berserk', 'Berserk', 'Kentaro Miura', '["Dark Fantasy"]',
                        1, 1, 1700000003000, 1, 'Golden Age arc', 'Berserk Deluxe', 1
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO media_entries (
                        id, media_type, source_id, url, title, favorite, date_added, initialized
                    ) VALUES (4, 'MANGA', 200, '/manga/vagabond', 'Vagabond', 0, 1700000004000, 1)
                    """.trimIndent(),
                )

                // Seed episodes & chapters
                st.execute(
                    """
                    INSERT INTO episodes (id, anime_id, url, name, episode_number, seen, bookmark, last_second_seen, total_seconds, date_fetch, date_upload)
                    VALUES (10, 1, '/ep/1', 'Session 1', 1.0, 1, 1, 1420, 1440, 1700001000000, 1700000500000)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO episodes (id, anime_id, url, name, episode_number, fillermark, date_fetch, date_upload)
                    VALUES (11, 1, '/ep/2', 'Session 2', 2.0, 1, 1700002000000, 1700001500000)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO chapters (id, manga_id, url, name, chapter_number, scanlator, read, bookmark, last_page_read, date_fetch, date_upload)
                    VALUES (20, 3, '/ch/1', 'Chapter 1', 1.0, 'DarkHorse', 1, 0, 42, 1700003000000, 1700002500000)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO chapters (id, manga_id, url, name, chapter_number, read, bookmark, date_fetch, date_upload)
                    VALUES (21, 3, '/ch/2', 'Chapter 2', 2.0, 0, 1, 1700004000000, 1700003500000)
                    """.trimIndent(),
                )

                // Seed categories & links
                st.execute(
                    "INSERT INTO categories (id, media_type, name, sort_order, flags) VALUES (1, 'ANIME', 'Watching', 0, 0)",
                )
                st.execute(
                    "INSERT INTO categories (id, media_type, name, sort_order, flags) VALUES (2, 'ANIME', 'Classics', 1, 0)",
                )
                st.execute(
                    "INSERT INTO categories (id, media_type, name, sort_order, flags) VALUES (3, 'MANGA', 'Seinen', 0, 0)",
                )
                st.execute("INSERT INTO entry_categories (entry_id, category_id) VALUES (1, 1)")
                st.execute("INSERT INTO entry_categories (entry_id, category_id) VALUES (1, 2)")
                st.execute("INSERT INTO entry_categories (entry_id, category_id) VALUES (3, 3)")

                // Seed history & tracks
                st.execute(
                    "INSERT INTO history (media_type, entry_id, item_id, last_read_at) VALUES ('ANIME', 1, 10, 1700010000000)",
                )
                st.execute(
                    "INSERT INTO history (media_type, entry_id, item_id, last_read_at) VALUES ('MANGA', 3, 20, 1700020000000)",
                )
                st.execute(
                    """
                    INSERT INTO tracks (media_type, entry_id, tracker_id, remote_id, title, progress, total_count, status, score, remote_url)
                    VALUES ('ANIME', 1, 1, 999, 'Cowboy Bebop', 1.0, 26, 1, 9.5, 'https://myanimelist.net/anime/1')
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO tracks (media_type, entry_id, tracker_id, remote_id, title, progress, total_count, status, score, remote_url)
                    VALUES ('MANGA', 3, 2, 888, 'Berserk', 1.0, 380, 1, 10.0, 'https://anilist.co/manga/30002')
                    """.trimIndent(),
                )

                // Seed extension repos (1 enabled, 1 disabled)
                st.execute(
                    """
                    INSERT INTO extension_repos (media_type, name, base_url, index_url, enabled)
                    VALUES ('ANIME', 'Enabled Repo', 'https://repo-enabled.invalid', 'https://repo-enabled.invalid/index.min.json', 1)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO extension_repos (media_type, name, base_url, index_url, enabled)
                    VALUES ('MANGA', 'Disabled Repo', 'https://repo-disabled.invalid', 'https://repo-disabled.invalid/index.min.json', 0)
                    """.trimIndent(),
                )

                // Seed custom buttons (one duplicate of pre-seeded "+85 s" + one new)
                st.execute(
                    "INSERT INTO custom_buttons (name, is_favorite, sort_index, content) VALUES ('+85 s', 1, 0, 'seek 85')",
                )
                st.execute(
                    "INSERT INTO custom_buttons (name, is_favorite, sort_index, content) VALUES ('Toggle Anime4K', 0, 1, 'cycle glsl-shaders')",
                )

                // Seed desktop-only tables
                st.execute(
                    """
                    INSERT INTO installed_extensions (pkg_name, media_type, name, version_name, version_code, lang, nsfw, apk_path)
                    VALUES ('eu.kanade.tachiyomi.animeextension.en.demo', 'ANIME', 'Demo Anime', '1.0', 1, 'en', 0, 'demo-a.apk')
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO installed_extensions (pkg_name, media_type, name, version_name, version_code, lang, nsfw, apk_path)
                    VALUES ('eu.kanade.tachiyomi.extension.en.demo', 'MANGA', 'Demo Manga', '1.0', 1, 'en', 0, 'demo-m.apk')
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO library_update_errors (entry_id, entry_title, media_type, source_id, message, timestamp)
                    VALUES (1, 'Cowboy Bebop', 'ANIME', 100, 'HTTP 503', 1700030000000)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO feed_items (media_type, source_id, name, query, filters_json, global, sort_order)
                    VALUES ('ANIME', 100, 'Global Top', 'bebop', '{}', 1, 0)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO feed_items (media_type, source_id, name, query, filters_json, global, sort_order)
                    VALUES ('MANGA', 200, 'Seinen Picks', '', '{}', 0, 1)
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO download_queue (id, media_type, entry_id, item_id, entry_title, item_name, source_id, item_url, status, progress, total, created_at)
                    VALUES ('dl-1', 'ANIME', 1, 10, 'Cowboy Bebop', 'Session 1', 100, '/ep/1', 'QUEUED', 0, 100, 1700040000000)
                    """.trimIndent(),
                )
            }
        }
    }
}
