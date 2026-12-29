package com.animetail.desktop

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupAnimeItem
import com.animetail.desktop.data.BackupCategoryItem
import com.animetail.desktop.data.BackupChapterItem
import com.animetail.desktop.data.BackupEpisodeItem
import com.animetail.desktop.data.BackupExtensionItem
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupMangaItem
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.BackupPayload
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EntryExtrasRecord
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.LegacyBackupPayload
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.GZIPOutputStream

class BackupManagerTest {

    @Test
    fun `round-trip export and import tachibk preserves library`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "test.tachibk")
        val srcDir = File(tempDir, "source").apply { mkdirs() }
        val srcExtras = DesktopExtrasStore(File(srcDir, "desktop_extras.db"))
        AndroidSqlDelightStore(srcDir).use { sourceDb ->
            srcExtras.use {
                val catId = sourceDb.upsertCategory(MediaType.ANIME, "Shonen", 0)
                val animeId = sourceDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 999L,
                        url = "/anime/op",
                        title = "One Piece",
                        favorite = true,
                    ),
                )
                sourceDb.setEntryCategoriesById(MediaType.ANIME, animeId, listOf(catId))
                sourceDb.upsertEpisodesByAnimeId(
                    animeId,
                    listOf(
                        EpisodeItem(
                            animeId = animeId,
                            url = "/ep/1",
                            name = "Ep 1",
                            episodeNumber = 1.0,
                            seen = true,
                            lastSecondSeen = 1200,
                            totalSeconds = 1400,
                        ),
                    ),
                )
                val mangaId = sourceDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 888L,
                        url = "/manga/op",
                        title = "One Piece Manga",
                        favorite = true,
                    ),
                )
                sourceDb.upsertChaptersByMangaId(
                    mangaId,
                    listOf(
                        ChapterItem(
                            mangaId = mangaId,
                            url = "/ch/1",
                            name = "Ch 1",
                            chapterNumber = 1.0,
                            read = false,
                            lastPageRead = 5,
                        ),
                    ),
                )
                val export = BackupManager.exportBackup(backupFile, sourceDb, srcExtras)
                export.animeExported shouldBe 1
                export.mangaExported shouldBe 1
            }
        }

        val tgtDir = File(tempDir, "target").apply { mkdirs() }
        val tgtExtras = DesktopExtrasStore(File(tgtDir, "desktop_extras.db"))
        AndroidSqlDelightStore(tgtDir).use { targetDb ->
            tgtExtras.use {
                val summary = BackupManager.importBackup(backupFile, targetDb, tgtExtras)
                summary.animeImported shouldBe 1
                summary.mangaImported shouldBe 1
                summary.episodesImported shouldBe 1
                summary.chaptersImported shouldBe 1

                val anime = targetDb.getLibraryEntries(MediaType.ANIME, tgtExtras)
                anime shouldHaveSize 1
                anime.first().title shouldBe "One Piece"
                targetDb.getEpisodeItems(anime.first().id).first().seen shouldBe true

                val manga = targetDb.getLibraryEntries(MediaType.MANGA, tgtExtras)
                manga shouldHaveSize 1
                targetDb.getChapterItems(manga.first().id).first().lastPageRead shouldBe 5L
            }
        }
    }

    @Test
    fun `imports legacy backup format`(@TempDir tempDir: File) {
        val legacy = LegacyBackupPayload(
            backupAnimeCategories = listOf(BackupCategoryItem(name = "Viendo", order = 0)),
            backupAnime = listOf(
                BackupAnimeItem(
                    source = 42L,
                    url = "/anime/cowboy",
                    title = "Cowboy Bebop",
                    categories = listOf(0),
                    episodes = listOf(BackupEpisodeItem(url = "/ep/1", name = "Session 1", episodeNumber = 1f)),
                ),
            ),
        )
        val encoded = ProtoBuf { encodeDefaults = false }.encodeToByteArray(legacy)
        val file = File(tempDir, "legacy.tachibk")
        GZIPOutputStream(file.outputStream()).use { it.write(encoded) }

        val legacyDir = File(tempDir, "legacy").apply { mkdirs() }
        val legacyExtras = DesktopExtrasStore(File(legacyDir, "desktop_extras.db"))
        AndroidSqlDelightStore(legacyDir).use { db ->
            legacyExtras.use {
                val summary = BackupManager.importBackup(file, db, legacyExtras)
                summary.animeImported shouldBe 1
                db.getLibraryEntries(MediaType.ANIME, legacyExtras).first().title shouldBe "Cowboy Bebop"
            }
        }
    }

    @Test
    fun `selective backup and restore preserves repos and custom buttons`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "selective.tachibk")
        val srcSelDir = File(tempDir, "src_sel").apply { mkdirs() }
        val srcSelExtras = DesktopExtrasStore(File(srcSelDir, "desktop_extras.db"))
        AndroidSqlDelightStore(srcSelDir).use { sourceDb ->
            srcSelExtras.use {
                sourceDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 101L,
                        url = "/anime/test",
                        title = "Test Anime",
                        favorite = true,
                    ),
                )
                sourceDb.upsertExtensionRepo(
                    ExtensionRepo(
                        mediaType = MediaType.ANIME,
                        name = "Keiyoushi",
                        baseUrl = "https://example.com/repo",
                        indexUrl = "https://example.com/repo/index.min.json",
                    ),
                )
                sourceDb.upsertCustomButton(
                    CustomButtonItem(
                        name = "Skip 85s",
                        isFavorite = true,
                        sortIndex = 0L,
                        content = "seek 85 relative",
                    ),
                )
                val export = BackupManager.exportBackup(
                    backupFile,
                    sourceDb,
                    srcSelExtras,
                    BackupOptions(libraryEntries = true, extensionRepos = true, customButtons = true),
                )
                export.animeExported shouldBe 1
                export.reposExported shouldBe 1
                (export.customButtonsExported >= 1) shouldBe true
            }
        }

        val preview = BackupManager.inspectBackup(backupFile)
        preview.animeCount shouldBe 1
        preview.reposCount shouldBe 1
        (preview.customButtonsCount >= 1) shouldBe true

        val partialDir = File(tempDir, "dst_partial").apply { mkdirs() }
        val partialExtras = DesktopExtrasStore(File(partialDir, "desktop_extras.db"))
        AndroidSqlDelightStore(partialDir).use { partialDb ->
            partialExtras.use {
                val res = BackupManager.importBackup(
                    backupFile,
                    partialDb,
                    partialExtras,
                    RestoreOptions(
                        libraryEntries = false,
                        categories = false,
                        episodesAndChapters = false,
                        tracking = false,
                        history = false,
                        extensionRepos = true,
                        customButtons = true,
                    ),
                )
                res.animeImported shouldBe 0
                res.reposImported shouldBe 1
                (res.customButtonsImported >= 1) shouldBe true
                partialDb.getLibraryEntries(MediaType.ANIME, partialExtras) shouldHaveSize 0
                partialDb.getExtensionRepos(MediaType.ANIME, partialExtras) shouldHaveSize 1
                partialDb.getCustomButtons().any { it.name == "Skip 85s" } shouldBe true
            }
        }

        val fullDir = File(tempDir, "dst_full").apply { mkdirs() }
        val fullExtras = DesktopExtrasStore(File(fullDir, "desktop_extras.db"))
        AndroidSqlDelightStore(fullDir).use { fullDb ->
            fullExtras.use {
                val res = BackupManager.importBackup(backupFile, fullDb, fullExtras, RestoreOptions())
                res.animeImported shouldBe 1
                res.reposImported shouldBe 1
                (res.customButtonsImported >= 1) shouldBe true
                fullDb.getLibraryEntries(MediaType.ANIME, fullExtras) shouldHaveSize 1
                fullDb.getExtensionRepos(MediaType.ANIME, fullExtras) shouldHaveSize 1
                fullDb.getCustomButtons().any { it.name == "Skip 85s" } shouldBe true
            }
        }
    }

    @Test
    fun `airing time stays out of anime backups and local airing time survives restore`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "airing.tachibk")
        val airingTimeMillis = 1_780_000_000_000L

        val srcAirDir = File(tempDir, "src_airing").apply { mkdirs() }
        val srcAirExtras = DesktopExtrasStore(File(srcAirDir, "desktop_extras.db"))
        AndroidSqlDelightStore(srcAirDir).use { sourceDb ->
            srcAirExtras.use {
                val animeId = sourceDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 777L,
                        url = "/anime/airing-show",
                        title = "Airing Show",
                        favorite = true,
                    ),
                )
                srcAirExtras.upsertEntryExtras(
                    EntryExtrasRecord(
                        mediaType = MediaType.ANIME,
                        sourceId = 777L,
                        url = "/anime/airing-show",
                        nextAiringEpisode = 12,
                        nextAiringTime = airingTimeMillis,
                    ),
                )
                BackupManager.exportBackup(backupFile, sourceDb, srcAirExtras)
                animeId shouldBe animeId
            }
        }

        // Verify fresh target DB does NOT receive airing time from the backup (Android commit #681)
        val freshAirDir = File(tempDir, "fresh_target").apply { mkdirs() }
        val freshAirExtras = DesktopExtrasStore(File(freshAirDir, "desktop_extras.db"))
        AndroidSqlDelightStore(freshAirDir).use { freshDb ->
            freshAirExtras.use {
                BackupManager.importBackup(backupFile, freshDb, freshAirExtras)
                val restored = freshDb.getLibraryEntries(MediaType.ANIME, freshAirExtras).single()
                val airing = freshAirExtras.getEntryExtras(MediaType.ANIME, restored.sourceId, restored.url)
                (airing?.nextAiringEpisode ?: 0) shouldBe 0
                (airing?.nextAiringTime ?: 0L) shouldBe 0L
            }
        }

        // Verify existing local airing time is preserved when restoring over an existing DB
        val localAiringMillis = 1_790_000_000_000L
        val existAirDir = File(tempDir, "existing_target").apply { mkdirs() }
        val existAirExtras = DesktopExtrasStore(File(existAirDir, "desktop_extras.db"))
        AndroidSqlDelightStore(existAirDir).use { existingDb ->
            existAirExtras.use {
                existingDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 777L,
                        url = "/anime/airing-show",
                        title = "Airing Show Local",
                        favorite = true,
                    ),
                )
                existAirExtras.upsertEntryExtras(
                    EntryExtrasRecord(
                        mediaType = MediaType.ANIME,
                        sourceId = 777L,
                        url = "/anime/airing-show",
                        nextAiringEpisode = 9,
                        nextAiringTime = localAiringMillis,
                    ),
                )

                BackupManager.importBackup(backupFile, existingDb, existAirExtras)
                val airing = existAirExtras.getEntryExtras(MediaType.ANIME, 777L, "/anime/airing-show")
                airing?.nextAiringEpisode shouldBe 9
                airing?.nextAiringTime shouldBe localAiringMillis
            }
        }
    }

    @Test
    fun `round-trip preserves android protobuf parity fields and backupExtensions`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "parity.tachibk")
        val srcParDir = File(tempDir, "src_parity").apply { mkdirs() }
        val srcParExtras = DesktopExtrasStore(File(srcParDir, "desktop_extras.db"))
        AndroidSqlDelightStore(srcParDir).use { srcDb ->
            srcParExtras.use {
                val parentId = srcDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 10L,
                        url = "/anime/parent",
                        title = "Parent Series",
                        favorite = true,
                        fetchType = "SEASONS",
                        audioLanguage = "ja",
                    ),
                )
                srcDb.updateEntryViewerFlags(MediaType.ANIME, 10L, "/anime/parent", 7L)
                srcDb.updateEntryUpdateStrategy(MediaType.ANIME, 10L, "/anime/parent", 1)

                val seasonId = srcDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 10L,
                        url = "/anime/s2",
                        title = "Season 2",
                        favorite = true,
                        fetchType = "EPISODES",
                        parentId = parentId,
                        seasonNumber = 2.0,
                        audioLanguage = "es",
                    ),
                )
                srcDb.upsertEpisodesByAnimeId(
                    seasonId,
                    listOf(
                        EpisodeItem(
                            animeId = seasonId,
                            url = "/ep/s2e1",
                            name = "S2E1",
                            episodeNumber = 1.0,
                            dateUpload = 1000L,
                            dateUploadOverride = 2000L,
                        ),
                    ),
                )

                val mangaId = srcDb.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 20L,
                        url = "/manga/parity",
                        title = "Parity Manga",
                        favorite = true,
                    ),
                )
                srcDb.updateEntryViewerFlags(MediaType.MANGA, 20L, "/manga/parity", 3L)
                srcDb.updateEntryUpdateStrategy(MediaType.MANGA, 20L, "/manga/parity", 1)
                srcDb.upsertChaptersByMangaId(
                    mangaId,
                    listOf(
                        ChapterItem(
                            mangaId = mangaId,
                            url = "/ch/1",
                            name = "Ch 1",
                            chapterNumber = 1.0,
                            dateUpload = 3000L,
                            dateUploadOverride = 4000L,
                        ),
                    ),
                )

                BackupManager.exportBackup(backupFile, srcDb, srcParExtras)
            }
        }

        val dstParDir = File(tempDir, "dst_parity").apply { mkdirs() }
        val dstParExtras = DesktopExtrasStore(File(dstParDir, "desktop_extras.db"))
        AndroidSqlDelightStore(dstParDir).use { dstDb ->
            dstParExtras.use {
                BackupManager.importBackup(backupFile, dstDb, dstParExtras)
                val anime = dstDb.getLibraryEntries(MediaType.ANIME, dstParExtras)
                val parent = anime.first { it.url == "/anime/parent" }
                val season = anime.first { it.url == "/anime/s2" }

                parent.fetchType shouldBe "SEASONS"
                parent.audioLanguage shouldBe "ja"
                season.fetchType shouldBe "EPISODES"
                season.seasonNumber shouldBe 2.0
                season.audioLanguage shouldBe "es"
                season.parentId shouldBe parent.id

                dstDb.getAnimeById(parent.id)?.viewer shouldBe 7L
                dstDb.getEntryUpdateStrategies(MediaType.ANIME)[parent.id] shouldBe 1
                dstDb.getEpisodeItems(season.id).single().dateUploadOverride shouldBe 2000L

                val manga = dstDb.getLibraryEntries(MediaType.MANGA, dstParExtras).single()
                dstDb.getMangaById(manga.id)?.user_reader_flags shouldBe 3L
                dstDb.getEntryUpdateStrategies(MediaType.MANGA)[manga.id] shouldBe 1
                dstDb.getChapterItems(manga.id).single().dateUploadOverride shouldBe 4000L
            }
        }

        // Verify Android wire payload fields decode cleanly (backupExtensions @504, memo, excludedScanlators, customStatus, autoDownload)
        val proto = ProtoBuf { encodeDefaults = false }
        val payload = BackupPayload(
            isLegacy = false,
            backupExtensions = listOf(BackupExtensionItem(pkgName = "eu.kanade.test", apk = byteArrayOf(1, 2, 3))),
            backupAnime = listOf(
                BackupAnimeItem(
                    source = 1L,
                    url = "/a",
                    title = "A",
                    episodeFlags = 2,
                    viewer_flags = 4,
                    updateStrategy = 1,
                    favoriteModifiedAt = 123L,
                    version = 5L,
                    memo = byteArrayOf(9, 8),
                    seasonFlags = 3L,
                    seasonNumber = 1.5,
                    seasonSourceOrder = 2L,
                    fetchType = 0,
                    customStatus = 2,
                    audioLanguage = "en",
                    autoDownload = 1L,
                    episodes = listOf(
                        BackupEpisodeItem(
                            url = "/e",
                            name = "E",
                            lastModifiedAt = 11L,
                            version = 2L,
                            memo = byteArrayOf(4),
                            dateUploadOverride = 999L,
                        ),
                    ),
                ),
            ),
            backupManga = listOf(
                BackupMangaItem(
                    source = 2L,
                    url = "/m",
                    title = "M",
                    viewer = 1,
                    chapterFlags = 5,
                    viewer_flags = 6,
                    updateStrategy = 1,
                    favoriteModifiedAt = 456L,
                    excludedScanlators = listOf("ScanA", "ScanB"),
                    version = 7L,
                    memo = byteArrayOf(7),
                    customStatus = 4,
                    chapters = listOf(
                        BackupChapterItem(
                            url = "/c",
                            name = "C",
                            lastModifiedAt = 22L,
                            version = 3L,
                            memo = byteArrayOf(5),
                            dateUploadOverride = 888L,
                        ),
                    ),
                ),
            ),
        )
        val raw = proto.encodeToByteArray(payload)
        val decoded = BackupManager.decodeBackupBytes(raw)
        decoded shouldBe payload
    }
}
