package com.animetail.desktop

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EntryExtrasRecord
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.sql.DriverManager

class AndroidSqlDelightMigrationTest {

    @Test
    fun legacySqliteFileMigratesLosslesslyToRealAndroidSqlDelightSchemas() {
        val tempRoot = Files.createTempDirectory("animetail-sqldelight-test").toFile()
        try {
            val legacyFile = File(tempRoot, "animetail.db")
            // 1. Seed a legacy SQLite database directly via JDBC (zero DesktopDatabase dependency)
            DriverManager.getConnection("jdbc:sqlite:${legacyFile.absolutePath}").use { c ->
                c.createStatement().use { s ->
                    s.execute(
                        """
                        CREATE TABLE media_entries (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            media_type TEXT NOT NULL,
                            source_id INTEGER NOT NULL,
                            url TEXT NOT NULL,
                            title TEXT NOT NULL,
                            custom_title TEXT,
                            artist TEXT,
                            author TEXT,
                            description TEXT,
                            genres_json TEXT NOT NULL DEFAULT '[]',
                            status INTEGER DEFAULT 0,
                            thumbnail_url TEXT,
                            background_url TEXT,
                            favorite INTEGER DEFAULT 0,
                            notes TEXT,
                            fetch_type TEXT DEFAULT 'EPISODES',
                            parent_id INTEGER,
                            season_number REAL DEFAULT -1.0,
                            skip_intro_length INTEGER DEFAULT 0,
                            audio_language TEXT,
                            next_airing_episode INTEGER DEFAULT 0,
                            next_airing_time INTEGER DEFAULT 0,
                            date_added INTEGER DEFAULT 0,
                            last_updated_at INTEGER DEFAULT 0,
                            viewer_flags INTEGER DEFAULT 0,
                            update_strategy INTEGER DEFAULT 0,
                            custom_status INTEGER DEFAULT 0,
                            initialized INTEGER DEFAULT 0,
                            last_modified_at INTEGER DEFAULT 0
                        )
                        """.trimIndent(),
                    )
                    s.execute(
                        """
                        CREATE TABLE episodes (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            anime_id INTEGER NOT NULL,
                            url TEXT NOT NULL,
                            name TEXT NOT NULL,
                            episode_number REAL DEFAULT -1.0,
                            date_upload INTEGER DEFAULT 0,
                            date_upload_override INTEGER DEFAULT 0,
                            date_fetch INTEGER DEFAULT 0,
                            scanlator TEXT,
                            summary TEXT,
                            preview_url TEXT,
                            seen INTEGER DEFAULT 0,
                            bookmark INTEGER DEFAULT 0,
                            fillermark INTEGER DEFAULT 0,
                            last_second_seen INTEGER DEFAULT 0,
                            total_seconds INTEGER DEFAULT 0,
                            source_order INTEGER DEFAULT 0
                        )
                        """.trimIndent(),
                    )
                    s.execute(
                        """
                        CREATE TABLE chapters (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            manga_id INTEGER NOT NULL,
                            url TEXT NOT NULL,
                            name TEXT NOT NULL,
                            chapter_number REAL DEFAULT -1.0,
                            date_upload INTEGER DEFAULT 0,
                            date_upload_override INTEGER DEFAULT 0,
                            date_fetch INTEGER DEFAULT 0,
                            scanlator TEXT,
                            read INTEGER DEFAULT 0,
                            bookmark INTEGER DEFAULT 0,
                            last_page_read INTEGER DEFAULT 0,
                            source_order INTEGER DEFAULT 0
                        )
                        """.trimIndent(),
                    )
                    s.execute(
                        "CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, media_type TEXT NOT NULL, name TEXT NOT NULL, sort_order INTEGER DEFAULT 0, flags INTEGER DEFAULT 0, secret INTEGER DEFAULT 0)",
                    )
                    s.execute("CREATE TABLE entry_categories (entry_id INTEGER NOT NULL, category_id INTEGER NOT NULL)")
                    s.execute(
                        "CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT, media_type TEXT NOT NULL, entry_id INTEGER NOT NULL, item_id INTEGER NOT NULL, last_read_at INTEGER NOT NULL, read_duration INTEGER DEFAULT 0)",
                    )
                    s.execute(
                        "CREATE TABLE tracks (id INTEGER PRIMARY KEY AUTOINCREMENT, media_type TEXT NOT NULL, entry_id INTEGER NOT NULL, tracker_id INTEGER NOT NULL, remote_id INTEGER NOT NULL, library_id INTEGER, title TEXT NOT NULL, progress REAL DEFAULT 0.0, total_count INTEGER DEFAULT 0, status INTEGER DEFAULT 0, score REAL DEFAULT 0.0, remote_url TEXT DEFAULT '', start_date INTEGER DEFAULT 0, finish_date INTEGER DEFAULT 0, is_private INTEGER DEFAULT 0)",
                    )
                    s.execute(
                        "CREATE TABLE custom_buttons (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, is_favorite INTEGER DEFAULT 0, sort_index INTEGER DEFAULT 0, content TEXT NOT NULL, on_startup TEXT DEFAULT '', long_press_content TEXT DEFAULT '')",
                    )
                    s.execute(
                        "CREATE TABLE extension_repos (id INTEGER PRIMARY KEY AUTOINCREMENT, media_type TEXT NOT NULL, name TEXT NOT NULL, base_url TEXT NOT NULL, index_url TEXT NOT NULL, last_synced_at INTEGER DEFAULT 0, enabled INTEGER DEFAULT 1)",
                    )

                    s.execute(
                        "INSERT INTO media_entries (id, media_type, source_id, url, title, author, genres_json, favorite, notes, date_added) VALUES (1, 'ANIME', 100, '/anime/cowboy-bebop', 'Cowboy Bebop', 'Shinichiro Watanabe', '[\"Action\",\"Sci-Fi\"]', 1, 'Classic', 1700000000000)",
                    )
                    s.execute(
                        "INSERT INTO media_entries (id, media_type, source_id, url, title, author, genres_json, favorite, notes, date_added) VALUES (2, 'MANGA', 200, '/manga/berserk', 'Berserk', 'Kentaro Miura', '[\"Seinen\",\"Dark Fantasy\"]', 1, 'Masterpiece', 1700000001000)",
                    )
                    s.execute(
                        "INSERT INTO episodes (id, anime_id, url, name, episode_number, seen) VALUES (10, 1, '/ep/1', 'Asteroid Blues', 1.0, 1)",
                    )
                    s.execute(
                        "INSERT INTO episodes (id, anime_id, url, name, episode_number, seen) VALUES (11, 1, '/ep/2', 'Stray Dog Strut', 2.0, 0)",
                    )
                    s.execute(
                        "INSERT INTO chapters (id, manga_id, url, name, chapter_number, read) VALUES (20, 2, '/ch/1', 'The Black Swordsman', 1.0, 1)",
                    )
                    s.execute(
                        "INSERT INTO categories (id, media_type, name, sort_order) VALUES (1, 'ANIME', 'Favorites', 0)",
                    )
                    s.execute(
                        "INSERT INTO categories (id, media_type, name, sort_order) VALUES (2, 'MANGA', 'Reading', 0)",
                    )
                    s.execute("INSERT INTO entry_categories (entry_id, category_id) VALUES (1, 1)")
                    s.execute("INSERT INTO entry_categories (entry_id, category_id) VALUES (2, 2)")
                    s.execute(
                        "INSERT INTO history (media_type, entry_id, item_id, last_read_at) VALUES ('ANIME', 1, 10, 1700000100000)",
                    )
                    s.execute(
                        "INSERT INTO history (media_type, entry_id, item_id, last_read_at) VALUES ('MANGA', 2, 20, 1700000200000)",
                    )
                    s.execute(
                        "INSERT INTO tracks (media_type, entry_id, tracker_id, remote_id, title, progress, total_count, status, score) VALUES ('ANIME', 1, 1, 12345, 'Cowboy Bebop', 1.0, 26, 1, 9.5)",
                    )
                    s.execute("INSERT INTO custom_buttons (name, content) VALUES ('Skip OP', 'seek 85')")
                    s.execute(
                        "INSERT INTO extension_repos (media_type, name, base_url, index_url) VALUES ('MANGA', 'Keiyoushi', 'https://keiyoushi.example', 'https://keiyoushi.example/index.json')",
                    )
                }
            }

            // 2. Open AndroidSqlDelightStore + DesktopExtrasStore directly and run lossless migration
            val extras = DesktopExtrasStore(File(tempRoot, "desktop_extras.db"))
            AndroidSqlDelightStore(tempRoot).use { store ->
                extras.use {
                    val report = store.migrateFromLegacySqliteFile(legacyFile, extras)
                    assertTrue(report.migrated)
                    assertTrue(report.backupFile?.exists() == true, "Expected .legacy.bak safety backup")
                    assertEquals(1, report.animeCount)
                    assertEquals(2, report.episodeCount)
                    assertEquals(1, report.mangaCount)
                    assertEquals(1, report.chapterCount)
                    assertEquals(2, report.categoryCount)
                    assertEquals(2, report.historyCount)
                    assertEquals(1, report.trackCount)
                    assertEquals(1, report.customButtonCount)
                    assertEquals(1, report.extensionRepoCount)

                    // 3. Query REAL Android SQLDelight tables directly
                    val favAnimes = store.animeDatabase.animesQueries.getFavorites().executeAsList()
                    assertEquals(1, favAnimes.size)
                    assertEquals("Cowboy Bebop", favAnimes.first().title)
                    assertEquals(listOf("Action", "Sci-Fi"), favAnimes.first().genre)
                    assertEquals("Classic", favAnimes.first().notes)

                    val eps = store.animeDatabase.episodesQueries
                        .getEpisodesByAnimeId(favAnimes.first()._id)
                        .executeAsList()
                    assertEquals(2, eps.size)
                    assertTrue(eps.any { it.name == "Asteroid Blues" && it.seen })

                    val favManga = store.mangaDatabase.mangaQueries.getFavorites().executeAsList()
                    assertEquals(1, favManga.size)
                    assertEquals("Berserk", favManga.first().remote_title)
                    assertEquals(listOf("Seinen", "Dark Fantasy"), favManga.first().remote_genre)

                    val chs = store.mangaDatabase.chapterQueries
                        .getChaptersByMangaId(favManga.first().id, 0L)
                        .executeAsList()
                    assertEquals(1, chs.size)
                    assertEquals("The Black Swordsman", chs.first().remote_name)

                    val buttons = store.animeDatabase.custom_buttonsQueries.findAll().executeAsList()
                    assertTrue(buttons.any { it.name == "Skip OP" && it.content == "seek 85" })

                    val repos = store.mangaDatabase.extension_reposQueries.findAll().executeAsList()
                    assertEquals(1, repos.size)
                    assertEquals("Keiyoushi", repos.first().name)

                    // 4. Verify SQLite file really contains Android's native schema version & tables
                    DriverManager.getConnection("jdbc:sqlite:${store.animeDbFile.absolutePath}").use { c ->
                        c.createStatement().use { s ->
                            s.executeQuery(
                                "SELECT name FROM sqlite_master WHERE type='table' AND name='animes'",
                            ).use { rs ->
                                assertTrue(rs.next(), "Expected Android animes table in tachiyomi.animedb")
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { tempRoot.deleteRecursively() }
        }
    }

    @Test
    fun androidSqlDelightStoreLiveCrudWritesDirectlyToAndroidSqlDelightDatabases() {
        val tempRoot = Files.createTempDirectory("animetail-sqldelight-live").toFile()
        try {
            val extras = DesktopExtrasStore(File(tempRoot, "desktop_extras.db"))
            AndroidSqlDelightStore(tempRoot).use { db ->
                extras.use {
                    // 1. Entries + setFavorite + notes + player prefs
                    val animeId = db.upsertEntry(
                        MediaEntry(
                            mediaType = MediaType.ANIME,
                            sourceId = 10L,
                            url = "/anime/frieren",
                            title = "Frieren",
                            genres = listOf("Fantasy", "Adventure"),
                            favorite = false,
                            notes = "Initial note",
                        ),
                    )
                    db.setFavorite(MediaType.ANIME, 10L, "/anime/frieren", true, System.currentTimeMillis())
                    db.updateEntryNotes(
                        MediaType.ANIME,
                        10L,
                        "/anime/frieren",
                        "Updated live note",
                        System.currentTimeMillis(),
                    )
                    db.updateEntryAudioLanguage(10L, "/anime/frieren", "ja")
                    extras.upsertEntryExtras(
                        EntryExtrasRecord(
                            mediaType = MediaType.ANIME,
                            sourceId = 10L,
                            url = "/anime/frieren",
                            skipIntroLength = 85,
                            audioLanguage = "ja",
                        ),
                    )

                    val animeRow = db.animeDatabase.animesQueries
                        .getAnimeByUrlAndSource("/anime/frieren", 10L)
                        .executeAsOneOrNull()
                    assertTrue(animeRow != null, "Expected live anime row in tachiyomi.animedb")
                    assertEquals("Frieren", animeRow!!.title)
                    assertTrue(animeRow.favorite, "Expected setFavorite(true) reflected live in SQLDelight")
                    assertEquals("Updated live note", animeRow.notes)
                    assertEquals("ja", animeRow.audio_language)

                    val mangaId = db.upsertEntry(
                        MediaEntry(
                            mediaType = MediaType.MANGA,
                            sourceId = 20L,
                            url = "/manga/vagabond",
                            title = "Vagabond",
                            genres = listOf("Historical", "Seinen"),
                            favorite = false,
                        ),
                    )
                    db.setFavorite(MediaType.MANGA, 20L, "/manga/vagabond", true, System.currentTimeMillis())
                    val mangaRow = db.mangaDatabase.mangaQueries
                        .getMangaByUrlAndSource(20L, "/manga/vagabond")
                        .executeAsOneOrNull()
                    assertTrue(mangaRow != null, "Expected live manga row in tachiyomi.db")
                    assertEquals("Vagabond", mangaRow!!.remote_title)
                    assertTrue(mangaRow.user_favorite_at != null, "Expected user_favorite_at set live in SQLDelight")

                    // 2. Episodes & Chapters + progress/flags
                    db.upsertEpisodesByAnimeId(
                        animeId,
                        listOf(
                            EpisodeItem(
                                animeId = animeId,
                                url = "/ep/frieren-1",
                                name = "The Journey's End",
                                episodeNumber = 1.0,
                            ),
                        ),
                    )
                    val ep1 = db.getEpisodeItems(animeId).first()
                    db.updateEpisodeProgressById(ep1.id, lastSecondSeen = 420L, totalSeconds = 1440L, seen = true)
                    db.setEpisodeFlag(10L, "/anime/frieren", "/ep/frieren-1", bookmark = true)
                    val epRow = db.animeDatabase.episodesQueries
                        .getEpisodeByUrlAndAnimeId("/ep/frieren-1", animeRow._id)
                        .executeAsOne()
                    assertTrue(epRow.seen)
                    assertTrue(epRow.bookmark)
                    assertEquals(420L, epRow.last_second_seen)

                    db.upsertChaptersByMangaId(
                        mangaId,
                        listOf(
                            ChapterItem(
                                mangaId = mangaId,
                                url = "/ch/vagabond-1",
                                name = "Shinmen Takezo",
                                chapterNumber = 1.0,
                            ),
                        ),
                    )
                    val ch1 = db.getChapterItems(mangaId).first()
                    db.updateChapterProgress(ch1.id, lastPageRead = 18L, read = true)
                    val chRow = db.mangaDatabase.chapterQueries
                        .getChapterByUrlAndMangaId(mangaRow.id, "/ch/vagabond-1")
                        .executeAsOne()
                    assertTrue(chRow.user_read)
                    assertEquals(18L, chRow.user_last_page_read)

                    // 3. Categories & links + rename
                    val animeCatId = db.upsertCategory(MediaType.ANIME, "Watching")
                    val mangaCatId = db.upsertCategory(MediaType.MANGA, "Plan to Read")
                    db.setEntryCategoriesById(MediaType.ANIME, animeId, listOf(animeCatId))
                    db.setEntryCategoriesById(MediaType.MANGA, mangaId, listOf(mangaCatId))
                    db.setCategorySecretById(MediaType.ANIME, animeCatId, true)
                    val linkedAnimeCats = db.animeDatabase.categoriesQueries
                        .getCategoriesByAnimeId(animeRow._id)
                        .executeAsList()
                    assertEquals(listOf("Watching"), linkedAnimeCats.map { it.name })
                    assertTrue(linkedAnimeCats.first().secret != 0L)
                    db.renameCategoryById(MediaType.MANGA, mangaCatId, "Top Manga")
                    assertTrue(
                        db.mangaDatabase.categoryQueries.getCategoriesByMangaId(mangaRow.id)
                            .executeAsList()
                            .any { it.name == "Top Manga" },
                    )

                    // 4. History
                    db.upsertHistory(MediaType.ANIME, 10L, "/anime/frieren", "/ep/frieren-1", 1_750_000_000_000L)
                    val animeHist = db.animeDatabase.animehistoryQueries
                        .getHistoryByAnimeId(animeRow._id)
                        .executeAsList()
                    assertTrue(animeHist.isNotEmpty(), "Expected live anime history in tachiyomi.animedb")
                    val mangaHist = db.mangaDatabase.historyQueries
                        .getHistoryByMangaId(mangaRow.id)
                        .executeAsList()
                    assertTrue(mangaHist.isNotEmpty(), "Expected live manga history in tachiyomi.db")

                    // 5. Tracks
                    db.upsertTrack(
                        10L,
                        "/anime/frieren",
                        TrackItem(
                            mediaType = MediaType.ANIME,
                            entryId = animeId,
                            trackerId = 2L,
                            remoteId = 999L,
                            title = "Sousou no Frieren",
                            progress = 1.0,
                            totalCount = 28,
                            status = 1,
                            score = 9.0,
                        ),
                    )
                    val animeTracks = db.animeDatabase.anime_syncQueries
                        .getTracksByAnimeId(animeRow._id)
                        .executeAsList()
                    assertEquals(1, animeTracks.size)
                    assertEquals("Sousou no Frieren", animeTracks.first().title)
                    assertEquals(1, db.getTracksByEntryId(MediaType.ANIME, animeId).size)

                    // 6. Custom buttons & toggle
                    val btnId = db.upsertCustomButton(CustomButtonItem(name = "Anime4K", content = "cycle shaders"))
                    db.toggleCustomButtonFavoriteByName("Anime4K")
                    assertTrue(btnId >= 0L)
                    val liveButtons = db.animeDatabase.custom_buttonsQueries.findAll().executeAsList()
                    assertTrue(liveButtons.any { it.name == "Anime4K" && it.isFavorite })

                    // 7. Extension repos
                    db.upsertExtensionRepo(
                        ExtensionRepo(
                            mediaType = MediaType.MANGA,
                            name = "Live Repo",
                            baseUrl = "https://repo.example.com",
                            indexUrl = "https://repo.example.com/index.min.json",
                        ),
                    )
                    val liveRepo = db.mangaDatabase.extension_reposQueries
                        .findOne("https://repo.example.com")
                        .executeAsOneOrNull()
                    assertTrue(liveRepo != null, "Expected live extension repo in tachiyomi.db")
                    assertEquals("Live Repo", liveRepo!!.name)

                    // 8. Verify directly via raw JDBC on tachiyomi.animedb & tachiyomi.db
                    DriverManager.getConnection("jdbc:sqlite:${db.animeDbFile.absolutePath}").use { c ->
                        c.createStatement().use { s ->
                            s.executeQuery(
                                "SELECT COUNT(*) FROM animes WHERE title='Frieren' AND favorite=1",
                            ).use { rs ->
                                assertTrue(rs.next() && rs.getInt(1) == 1)
                            }
                        }
                    }
                    DriverManager.getConnection("jdbc:sqlite:${db.mangaDbFile.absolutePath}").use { c ->
                        c.createStatement().use { s ->
                            s.executeQuery("SELECT COUNT(*) FROM manga WHERE remote_title='Vagabond'").use { rs ->
                                assertTrue(rs.next() && rs.getInt(1) == 1)
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { tempRoot.deleteRecursively() }
        }
    }
}
