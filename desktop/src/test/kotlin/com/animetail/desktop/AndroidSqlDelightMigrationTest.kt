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
}
