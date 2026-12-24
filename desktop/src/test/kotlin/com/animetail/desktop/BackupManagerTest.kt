package com.animetail.desktop

import com.animetail.desktop.data.BackupAnimeItem
import com.animetail.desktop.data.BackupCategoryItem
import com.animetail.desktop.data.BackupEpisodeItem
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.EpisodeItem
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
        DesktopDatabase(File(tempDir, "source.db")).use { sourceDb ->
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
            sourceDb.setEntryCategories(animeId, listOf(catId))
            sourceDb.upsertEpisodes(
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
            sourceDb.upsertChapters(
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
            val export = BackupManager.exportBackup(backupFile, sourceDb)
            export.animeExported shouldBe 1
            export.mangaExported shouldBe 1
        }

        DesktopDatabase(File(tempDir, "target.db")).use { targetDb ->
            val summary = BackupManager.importBackup(backupFile, targetDb)
            summary.animeImported shouldBe 1
            summary.mangaImported shouldBe 1
            summary.episodesImported shouldBe 1
            summary.chaptersImported shouldBe 1

            val anime = targetDb.getLibraryEntries(MediaType.ANIME)
            anime shouldHaveSize 1
            anime.first().title shouldBe "One Piece"
            targetDb.getEpisodes(anime.first().id).first().seen shouldBe true

            val manga = targetDb.getLibraryEntries(MediaType.MANGA)
            manga shouldHaveSize 1
            targetDb.getChapters(manga.first().id).first().lastPageRead shouldBe 5L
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

        DesktopDatabase(File(tempDir, "legacy.db")).use { db ->
            val summary = BackupManager.importBackup(file, db)
            summary.animeImported shouldBe 1
            db.getLibraryEntries(MediaType.ANIME).first().title shouldBe "Cowboy Bebop"
        }
    }

    @Test
    fun `selective backup and restore preserves repos and custom buttons`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "selective.tachibk")
        DesktopDatabase(File(tempDir, "src.db")).use { sourceDb ->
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
                BackupOptions(libraryEntries = true, extensionRepos = true, customButtons = true),
            )
            export.animeExported shouldBe 1
            export.reposExported shouldBe 1
            export.customButtonsExported shouldBe 1
        }

        val preview = BackupManager.inspectBackup(backupFile)
        preview.animeCount shouldBe 1
        preview.reposCount shouldBe 1
        preview.customButtonsCount shouldBe 1

        DesktopDatabase(File(tempDir, "dst_partial.db")).use { partialDb ->
            val res = BackupManager.importBackup(
                backupFile,
                partialDb,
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
            res.customButtonsImported shouldBe 1
            partialDb.getLibraryEntries(MediaType.ANIME) shouldHaveSize 0
            partialDb.getExtensionRepos(MediaType.ANIME) shouldHaveSize 1
            partialDb.getCustomButtons().first().name shouldBe "Skip 85s"
        }

        DesktopDatabase(File(tempDir, "dst_full.db")).use { fullDb ->
            val res = BackupManager.importBackup(backupFile, fullDb, RestoreOptions())
            res.animeImported shouldBe 1
            res.reposImported shouldBe 1
            res.customButtonsImported shouldBe 1
            fullDb.getLibraryEntries(MediaType.ANIME) shouldHaveSize 1
            fullDb.getExtensionRepos(MediaType.ANIME) shouldHaveSize 1
            fullDb.getCustomButtons() shouldHaveSize 1
        }
    }

    @Test
    fun `airing time stays out of anime backups and local airing time survives restore`(@TempDir tempDir: File) {
        val backupFile = File(tempDir, "airing.tachibk")
        val airingTimeMillis = 1_780_000_000_000L

        DesktopDatabase(File(tempDir, "src_airing.db")).use { sourceDb ->
            val animeId = sourceDb.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 777L,
                    url = "/anime/airing-show",
                    title = "Airing Show",
                    favorite = true,
                ),
            )
            sourceDb.updateEntryAiringTime(animeId, nextAiringEpisode = 12, nextAiringTime = airingTimeMillis)
            BackupManager.exportBackup(backupFile, sourceDb)
        }

        // Verify fresh target DB does NOT receive airing time from the backup (Android commit #681)
        DesktopDatabase(File(tempDir, "fresh_target.db")).use { freshDb ->
            BackupManager.importBackup(backupFile, freshDb)
            val restored = freshDb.getLibraryEntries(MediaType.ANIME).single()
            val airing = freshDb.getEntryAiringTime(restored.id)
            airing?.nextAiringEpisode shouldBe 0
            airing?.nextAiringTime shouldBe 0L
        }

        // Verify existing local airing time is preserved when restoring over an existing DB
        val localAiringMillis = 1_790_000_000_000L
        DesktopDatabase(File(tempDir, "existing_target.db")).use { existingDb ->
            val existingId = existingDb.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 777L,
                    url = "/anime/airing-show",
                    title = "Airing Show Local",
                    favorite = true,
                ),
            )
            existingDb.updateEntryAiringTime(existingId, nextAiringEpisode = 9, nextAiringTime = localAiringMillis)

            BackupManager.importBackup(backupFile, existingDb)
            val airing = existingDb.getEntryAiringTime(existingId)
            airing?.nextAiringEpisode shouldBe 9
            airing?.nextAiringTime shouldBe localAiringMillis
        }
    }
}
