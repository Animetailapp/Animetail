package com.animetail.desktop

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.sql.DriverManager

class AndroidSqlDelightMigrationTest {

    @Test
    fun legacyDesktopDatabaseMigratesLosslesslyToRealAndroidSqlDelightSchemas() {
        val tempRoot = Files.createTempDirectory("animetail-sqldelight-test").toFile()
        try {
            val legacyFile = File(tempRoot, "animetail.db")
            // 1. Seed a legacy DesktopDatabase
            val legacyDb = DesktopDatabase(legacyFile)
            val animeId = legacyDb.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 100L,
                    url = "/anime/cowboy-bebop",
                    title = "Cowboy Bebop",
                    author = "Shinichiro Watanabe",
                    genres = listOf("Action", "Sci-Fi"),
                    favorite = true,
                    notes = "Classic",
                    dateAdded = 1_700_000_000_000L,
                ),
            )
            legacyDb.upsertEpisodes(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/ep/1", name = "Asteroid Blues", episodeNumber = 1.0, seen = true),
                    EpisodeItem(animeId = animeId, url = "/ep/2", name = "Stray Dog Strut", episodeNumber = 2.0, seen = false),
                ),
            )
            val mangaId = legacyDb.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 200L,
                    url = "/manga/berserk",
                    title = "Berserk",
                    author = "Kentaro Miura",
                    genres = listOf("Seinen", "Dark Fantasy"),
                    favorite = true,
                    notes = "Masterpiece",
                    dateAdded = 1_700_000_001_000L,
                ),
            )
            legacyDb.upsertChapters(
                mangaId,
                listOf(
                    ChapterItem(mangaId = mangaId, url = "/ch/1", name = "The Black Swordsman", chapterNumber = 1.0, read = true),
                ),
            )
            val animeCatId = legacyDb.upsertCategory(MediaType.ANIME, "Favorites")
            val mangaCatId = legacyDb.upsertCategory(MediaType.MANGA, "Reading")
            legacyDb.setEntryCategories(animeId, listOf(animeCatId))
            legacyDb.setEntryCategories(mangaId, listOf(mangaCatId))
            val ep1 = legacyDb.getEpisodes(animeId).first { it.url == "/ep/1" }
            val ch1 = legacyDb.getChapters(mangaId).first { it.url == "/ch/1" }
            legacyDb.upsertHistory(MediaType.ANIME, animeId, ep1.id, 1_700_000_100_000L)
            legacyDb.upsertHistory(MediaType.MANGA, mangaId, ch1.id, 1_700_000_200_000L)
            legacyDb.upsertTrack(
                TrackItem(
                    mediaType = MediaType.ANIME,
                    entryId = animeId,
                    trackerId = 1L,
                    remoteId = 12345L,
                    title = "Cowboy Bebop",
                    progress = 1.0,
                    totalCount = 26,
                    status = 1,
                    score = 9.5,
                ),
            )
            legacyDb.upsertCustomButton(CustomButtonItem(name = "Skip OP", content = "seek 85"))
            legacyDb.upsertExtensionRepo(
                ExtensionRepo(
                    mediaType = MediaType.MANGA,
                    name = "Keiyoushi",
                    baseUrl = "https://keiyoushi.example",
                    indexUrl = "https://keiyoushi.example/index.json",
                ),
            )
            legacyDb.close()

            // Remove marker & DBs generated during first seed so we test migrating an existing pre-SQLDelight file!
            File(tempRoot, ".sqldelight_migrated_v1").delete()
            File(tempRoot, "tachiyomi.db").delete()
            File(tempRoot, "tachiyomi.animedb").delete()
            File(tempRoot, "tachiyomi.db-wal").delete()
            File(tempRoot, "tachiyomi.db-shm").delete()
            File(tempRoot, "tachiyomi.animedb-wal").delete()
            File(tempRoot, "tachiyomi.animedb-shm").delete()

            // 2. Open AndroidSqlDelightStore directly and run lossless migration
            AndroidSqlDelightStore(tempRoot).use { store ->
                val report = store.migrateFromLegacyIfNeeded(legacyFile)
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
                        s.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='animes'").use { rs ->
                            assertTrue(rs.next(), "Expected Android animes table in tachiyomi.animedb")
                        }
                    }
                }
            }
        } finally {
            runCatching { tempRoot.deleteRecursively() }
        }
    }

    @Test
    fun desktopDatabaseLiveCrudWritesDirectlyToAndroidSqlDelightDatabases() {
        val tempRoot = Files.createTempDirectory("animetail-sqldelight-live").toFile()
        try {
            val db = DesktopDatabase(File(tempRoot, "animetail.db"))
            try {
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
                db.setFavorite(animeId, true)
                db.updateEntryNotes(animeId, "Updated live note")
                db.updateEntryPlayerPrefs(animeId, skipIntroLength = 85, audioLanguage = "ja")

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
                db.setFavorite(mangaId, true)
                val mangaRow = db.mangaDatabase.mangaQueries
                    .getMangaByUrlAndSource(20L, "/manga/vagabond")
                    .executeAsOneOrNull()
                assertTrue(mangaRow != null, "Expected live manga row in tachiyomi.db")
                assertEquals("Vagabond", mangaRow!!.remote_title)
                assertTrue(mangaRow.user_favorite_at != null, "Expected user_favorite_at set live in SQLDelight")

                // 2. Episodes & Chapters + progress/flags
                db.upsertEpisodes(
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
                val ep1 = db.getEpisodes(animeId).first()
                db.updateEpisodeProgress(ep1.id, lastSecondSeen = 420L, totalSeconds = 1440L, seen = true)
                db.setEpisodeBookmark(ep1.id, true)
                val epRow = db.animeDatabase.episodesQueries
                    .getEpisodeByUrlAndAnimeId("/ep/frieren-1", animeRow._id)
                    .executeAsOne()
                assertTrue(epRow.seen)
                assertTrue(epRow.bookmark)
                assertEquals(420L, epRow.last_second_seen)

                db.upsertChapters(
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
                val ch1 = db.getChapters(mangaId).first()
                db.updateChapterProgress(ch1.id, lastPageRead = 18L, read = true)
                val chRow = db.mangaDatabase.chapterQueries
                    .getChapterByUrlAndMangaId(mangaRow.id, "/ch/vagabond-1")
                    .executeAsOne()
                assertTrue(chRow.user_read)
                assertEquals(18L, chRow.user_last_page_read)

                // 3. Categories & links + rename
                val animeCatId = db.upsertCategory(MediaType.ANIME, "Watching")
                val mangaCatId = db.upsertCategory(MediaType.MANGA, "Plan to Read")
                db.setEntryCategories(animeId, listOf(animeCatId))
                db.setEntryCategories(mangaId, listOf(mangaCatId))
                db.setCategorySecret(animeCatId, true)
                val linkedAnimeCats = db.animeDatabase.categoriesQueries
                    .getCategoriesByAnimeId(animeRow._id)
                    .executeAsList()
                assertEquals(listOf("Watching"), linkedAnimeCats.map { it.name })
                assertTrue(linkedAnimeCats.first().secret != 0L)
                db.renameCategory(mangaCatId, "Top Manga")
                assertTrue(
                    db.mangaDatabase.categoryQueries.getCategoriesByMangaId(mangaRow.id)
                        .executeAsList()
                        .any { it.name == "Top Manga" },
                )

                // 4. History (recorded automatically by updateEpisodeProgress/updateChapterProgress + explicit upsert)
                db.upsertHistory(MediaType.ANIME, animeId, ep1.id, 1_750_000_000_000L)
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
                assertEquals(1, db.getTracks(animeId).size)

                // 6. Custom buttons & toggle
                val btnId = db.upsertCustomButton(CustomButtonItem(name = "Anime4K", content = "cycle shaders"))
                db.toggleCustomButtonFavorite(btnId)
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
                DriverManager.getConnection("jdbc:sqlite:${db.sqlDelight.animeDbFile.absolutePath}").use { c ->
                    c.createStatement().use { s ->
                        s.executeQuery("SELECT COUNT(*) FROM animes WHERE title='Frieren' AND favorite=1").use { rs ->
                            assertTrue(rs.next() && rs.getInt(1) == 1)
                        }
                    }
                }
                DriverManager.getConnection("jdbc:sqlite:${db.sqlDelight.mangaDbFile.absolutePath}").use { c ->
                    c.createStatement().use { s ->
                        s.executeQuery("SELECT COUNT(*) FROM manga WHERE remote_title='Vagabond'").use { rs ->
                            assertTrue(rs.next() && rs.getInt(1) == 1)
                        }
                    }
                }
            } finally {
                db.close()
            }
        } finally {
            runCatching { tempRoot.deleteRecursively() }
        }
    }
}
