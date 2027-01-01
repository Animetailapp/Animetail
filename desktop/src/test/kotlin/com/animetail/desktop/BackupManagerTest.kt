package com.animetail.desktop

import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EntryExtrasRecord
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.InstalledExtensionRecord
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.backup.BackupDecoder
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupChapter
import eu.kanade.tachiyomi.data.backup.models.BackupEpisode
import eu.kanade.tachiyomi.data.backup.models.BackupExtension
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.BackupSourcePreferences
import eu.kanade.tachiyomi.data.backup.models.BooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.FloatPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.LegacyBackup
import eu.kanade.tachiyomi.data.backup.models.LongPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringSetPreferenceValue
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import org.json.JSONObject
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.core.common.preference.Preference
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import eu.kanade.tachiyomi.data.backup.create.BackupOptions as AndroidBackupOptions
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions as AndroidRestoreOptions

class BackupManagerTest {

    @Serializable
    private data class PreMigrationDesktopPref(
        @ProtoNumber(1) val key: String = "",
        @ProtoNumber(2) val value: String = "",
    )

    @Serializable
    private data class PreMigrationDesktopSourcePrefs(
        @ProtoNumber(1) val sourceKey: String = "",
        @ProtoNumber(2) val prefs: List<PreMigrationDesktopPref> = emptyList(),
    )

    @Serializable
    private data class PreMigrationDesktopBackup(
        @ProtoNumber(104) val backupPreferences: List<PreMigrationDesktopPref> = emptyList(),
        @ProtoNumber(105) val backupSourcePreferences: List<PreMigrationDesktopSourcePrefs> = emptyList(),
        @ProtoNumber(500) val isLegacy: Boolean = false,
        @ProtoNumber(501) val backupAnime: List<BackupAnime> = emptyList(),
    )

    private val androidProto = ProtoBuf { encodeDefaults = false }

    private fun gunzip(file: File): ByteArray {
        val raw = file.readBytes()
        return if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(raw)).use { it.readBytes() }
        } else {
            raw
        }
    }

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
        val legacy = LegacyBackup(
            backupAnimeCategories = listOf(BackupCategory(name = "Viendo", order = 0L)),
            backupAnime = listOf(
                BackupAnime(
                    source = 42L,
                    url = "/anime/cowboy",
                    title = "Cowboy Bebop",
                    categories = listOf(0L),
                    episodes = listOf(BackupEpisode(url = "/ep/1", name = "Session 1", episodeNumber = 1f)),
                ),
            ),
        )
        val encoded = androidProto.encodeToByteArray(legacy)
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
                srcDb.setExcludedScanlators(mangaId, setOf("ScanA", "ScanB"))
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
                dstDb.getExcludedScanlators(manga.id) shouldContainExactlyInAnyOrder setOf("ScanA", "ScanB")
                dstDb.getChapterItems(manga.id).single().dateUploadOverride shouldBe 4000L
            }
        }

        // Verify Android wire payload fields decode cleanly (backupExtensions @504, memo, excludedScanlators, customStatus, autoDownload)
        val payload = Backup(
            isLegacy = false,
            backupExtensions = listOf(BackupExtension(pkgName = "eu.kanade.test", apk = byteArrayOf(1, 2, 3))),
            backupAnime = listOf(
                BackupAnime(
                    source = 1L,
                    url = "/a",
                    title = "A",
                    episodeFlags = 2,
                    viewer_flags = 4,
                    updateStrategy = AnimeUpdateStrategy.ONLY_FETCH_ONCE,
                    favoriteModifiedAt = 123L,
                    version = 5L,
                    memo = byteArrayOf(9, 8),
                    seasonFlags = 3L,
                    seasonNumber = 1.5,
                    seasonSourceOrder = 2L,
                    fetchType = FetchType.Seasons,
                    customStatus = 2,
                    audioLanguage = "en",
                    autoDownload = 1L,
                    episodes = listOf(
                        BackupEpisode(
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
                BackupManga(
                    source = 2L,
                    url = "/m",
                    title = "M",
                    viewer = 1,
                    chapterFlags = 5,
                    viewer_flags = 6,
                    updateStrategy = UpdateStrategy.ONLY_FETCH_ONCE,
                    favoriteModifiedAt = 456L,
                    excludedScanlators = listOf("ScanA", "ScanB"),
                    version = 7L,
                    memo = byteArrayOf(7),
                    customStatus = 4,
                    chapters = listOf(
                        BackupChapter(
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
        val raw = androidProto.encodeToByteArray(payload)
        val decoded = BackupManager.decodeBackupBytes(raw)
        decoded.isLegacy shouldBe false
        decoded.backupExtensions.single().pkgName shouldBe "eu.kanade.test"
        decoded.backupExtensions.single().apk.contentEquals(byteArrayOf(1, 2, 3)) shouldBe true
        decoded.backupAnime.single().fetchType shouldBe FetchType.Seasons
        decoded.backupAnime.single().updateStrategy shouldBe AnimeUpdateStrategy.ONLY_FETCH_ONCE
        decoded.backupAnime.single().memo.contentEquals(byteArrayOf(9, 8)) shouldBe true
        decoded.backupManga.single().excludedScanlators shouldBe listOf("ScanA", "ScanB")
        decoded.backupManga.single().updateStrategy shouldBe UpdateStrategy.ONLY_FETCH_ONCE
    }

    @Test
    fun `bidirectional Android to Desktop and Desktop to Android sealed PreferenceValue wire parity`(
        @TempDir tempDir: File,
    ) = runBlocking {
        // 1. Android -> Desktop: Android-created Backup with all 6 sealed PreferenceValue variants
        val androidBackup = Backup(
            isLegacy = false,
            backupPreferences = listOf(
                BackupPreference("android_str", StringPreferenceValue("hi")),
                BackupPreference("android_int", IntPreferenceValue(7)),
                BackupPreference("android_long", LongPreferenceValue(123_456_789_012L)),
                BackupPreference("android_float", FloatPreferenceValue(2.5f)),
                BackupPreference("android_bool", BooleanPreferenceValue(true)),
                BackupPreference("android_set", StringSetPreferenceValue(setOf("one", "two"))),
            ),
            backupSourcePreferences = listOf(
                BackupSourcePreferences(
                    sourceKey = "source_4242.json",
                    prefs = listOf(
                        BackupPreference("quality", StringPreferenceValue("1080p")),
                        BackupPreference("retries", IntPreferenceValue(3)),
                        BackupPreference("timeout_ms", LongPreferenceValue(9_000_000_000L)),
                        BackupPreference("rate_limit", FloatPreferenceValue(1.25f)),
                        BackupPreference("use_hls", BooleanPreferenceValue(true)),
                        BackupPreference("mirrors", StringSetPreferenceValue(setOf("m1", "m2"))),
                    ),
                ),
            ),
            backupAnime = listOf(
                BackupAnime(source = 4242L, url = "/anime/wire", title = "Wire Parity Show"),
            ),
        )
        val androidFile = File(tempDir, "from_android.tachibk")
        GZIPOutputStream(androidFile.outputStream()).use { it.write(androidProto.encodeToByteArray(androidBackup)) }

        val importDir = File(tempDir, "import_db").apply { mkdirs() }
        val importExtras = DesktopExtrasStore(File(importDir, "desktop_extras.db"))
        val importedPrefsDir = File(tempDir, "imported_source_prefs")
        val settingsStore = SettingsStore(File(tempDir, "settings.json")).apply {
            update { it.copy(themeMode = DesktopThemeMode.DARK, appLanguage = "es") }
        }
        val desktopExportFile = File(tempDir, "from_desktop.tachibk")

        AndroidSqlDelightStore(importDir).use { db ->
            importExtras.use {
                val decoded = BackupManager.decodeBackupBytes(androidFile.readBytes())
                decoded.backupPreferences shouldBe androidBackup.backupPreferences
                decoded.backupSourcePreferences shouldBe androidBackup.backupSourcePreferences

                val importSummary = BackupManager.importBackup(
                    file = androidFile,
                    sqlDelight = db,
                    extrasStore = importExtras,
                    options = AndroidRestoreOptions(),
                    settingsStore = settingsStore,
                    extensionPrefsDir = importedPrefsDir,
                )
                importSummary.animeImported shouldBe 1
                importSummary.sourcePreferencesImported shouldBe 1

                val restoredJson = JSONObject(File(importedPrefsDir, "source_4242.json").readText(Charsets.UTF_8))
                restoredJson.getString("quality") shouldBe "1080p"
                restoredJson.getInt("retries") shouldBe 3
                restoredJson.getLong("timeout_ms") shouldBe 9_000_000_000L
                restoredJson.getDouble("rate_limit") shouldBe 1.25
                restoredJson.getBoolean("use_hls") shouldBe true
                val restoredMirrors = restoredJson.getJSONArray("mirrors")
                (0 until restoredMirrors.length()).map { restoredMirrors.getString(it) } shouldContainExactlyInAnyOrder
                    listOf("m1", "m2")

                // 2. Desktop -> Android: re-export and decode strictly using Android ProtoBuf & BackupDecoder
                val exportSummary = BackupManager.exportBackup(
                    targetFile = desktopExportFile,
                    sqlDelight = db,
                    extrasStore = importExtras,
                    options = AndroidBackupOptions(),
                    settingsStore = settingsStore,
                    extensionPrefsDir = importedPrefsDir,
                )
                exportSummary.animeExported shouldBe 1
                exportSummary.settingsExported shouldBe true
                exportSummary.sourcePreferencesExported shouldBe 1
            }
        }

        // Strict Android ProtoBuf decoding (no fallback)
        val decodedByAndroid = androidProto.decodeFromByteArray<Backup>(gunzip(desktopExportFile))
        decodedByAndroid.isLegacy shouldBe false
        decodedByAndroid.backupAnime.single().title shouldBe "Wire Parity Show"
        val appPref = decodedByAndroid.backupPreferences.single { it.key == "desktop_app_settings_json" }
        (appPref.value is StringPreferenceValue) shouldBe true

        val sourcePrefs = decodedByAndroid.backupSourcePreferences.single {
            it.sourceKey == "source_4242.json"
        }.prefs.associateBy { it.key }
        sourcePrefs["quality"]?.value shouldBe StringPreferenceValue("1080p")
        sourcePrefs["retries"]?.value shouldBe IntPreferenceValue(3)
        sourcePrefs["timeout_ms"]?.value shouldBe LongPreferenceValue(9_000_000_000L)
        sourcePrefs["rate_limit"]?.value shouldBe FloatPreferenceValue(1.25f)
        sourcePrefs["use_hls"]?.value shouldBe BooleanPreferenceValue(true)
        sourcePrefs["mirrors"]?.value shouldBe StringSetPreferenceValue(setOf("m1", "m2"))

        // Android streaming BackupDecoder agrees 1:1
        val decoder = BackupDecoder(androidProto)
        val meta = decoder.decodeMetadata(desktopExportFile)
        meta.animeCount shouldBe 1
        meta.mangaCount shouldBe 0
        decoder.decodeAnimeEntries(desktopExportFile).toList().single().title shouldBe "Wire Parity Show"
    }

    @Test
    fun `decodes pre-migration desktop plain-string BackupPreference via legacy fallback`(@TempDir tempDir: File) {
        val srcSettingsFile = File(tempDir, "src_settings.json")
        SettingsStore(srcSettingsFile).update {
            it.copy(themeMode = DesktopThemeMode.DARK, appLanguage = "fr")
        }
        val legacyDesktopPayload = PreMigrationDesktopBackup(
            backupPreferences = listOf(
                PreMigrationDesktopPref(
                    key = "desktop_app_settings_json",
                    value = srcSettingsFile.readText(Charsets.UTF_8),
                ),
            ),
            backupSourcePreferences = listOf(
                PreMigrationDesktopSourcePrefs(
                    sourceKey = "source_77.json",
                    prefs = listOf(PreMigrationDesktopPref(key = "server", value = "Mega,Fast")),
                ),
            ),
            isLegacy = false,
            backupAnime = listOf(BackupAnime(source = 77L, url = "/anime/old", title = "Old Desktop Entry")),
        )
        val legacyFile = File(tempDir, "pre_migration_desktop.tachibk")
        GZIPOutputStream(legacyFile.outputStream()).use {
            it.write(androidProto.encodeToByteArray(legacyDesktopPayload))
        }

        val targetDir = File(tempDir, "target").apply { mkdirs() }
        val targetExtras = DesktopExtrasStore(File(targetDir, "desktop_extras.db"))
        val targetSettings = SettingsStore(File(tempDir, "target_settings.json"))
        val targetPrefsDir = File(tempDir, "target_source_prefs")
        AndroidSqlDelightStore(targetDir).use { db ->
            targetExtras.use {
                val summary = BackupManager.importBackup(
                    file = legacyFile,
                    sqlDelight = db,
                    extrasStore = targetExtras,
                    options = AndroidRestoreOptions(),
                    settingsStore = targetSettings,
                    extensionPrefsDir = targetPrefsDir,
                )
                summary.animeImported shouldBe 1
                summary.settingsRestored shouldBe true
                summary.sourcePreferencesImported shouldBe 1
                db.getLibraryEntries(MediaType.ANIME, targetExtras).single().title shouldBe "Old Desktop Entry"
                targetSettings.current.appLanguage shouldBe "fr"
                targetSettings.current.themeMode shouldBe DesktopThemeMode.DARK
                JSONObject(File(targetPrefsDir, "source_77.json").readText(Charsets.UTF_8)).getString("server") shouldBe
                    "Mega,Fast"
            }
        }
    }

    @Test
    fun `privateSettings readEntries and extensions flags honor Android BackupOptions and RestoreOptions`(
        @TempDir tempDir: File,
    ) {
        val srcDir = File(tempDir, "src").apply { mkdirs() }
        val srcExtras = DesktopExtrasStore(File(srcDir, "desktop_extras.db"))
        val srcSettings = SettingsStore(File(tempDir, "src_settings.json")).apply {
            update { s ->
                s.copy(
                    appLanguage = "ja",
                    playerExtra = s.playerExtra.copy(torrentServerPassword = "secret-torrent-pass"),
                    appExtra = s.appExtra.copy(
                        anilistToken = "secret-anilist",
                        googleDriveToken = "secret-gdrive",
                        appLockPinHash = "secret-pin-hash",
                    ),
                )
            }
        }
        val srcPrefsDir = File(tempDir, "src_prefs").apply { mkdirs() }
        val privateKey = Preference.privateKey("source_token")
        File(srcPrefsDir, "source_55.json").writeText(
            JSONObject()
                .put("preferred_quality", "720p")
                .put(privateKey, "top-secret-source-token")
                .toString(),
            Charsets.UTF_8,
        )
        val fakeApk = File(tempDir, "ext_source.apk").apply { writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3)) }

        val defaultBackupFile = File(tempDir, "default_opts.tachibk")
        val fullPrivateBackupFile = File(tempDir, "private_and_ext.tachibk")
        val libraryOnlyBackupFile = File(tempDir, "no_read_entries.tachibk")

        AndroidSqlDelightStore(srcDir).use { db ->
            srcExtras.use {
                // Library anime
                db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 55L,
                        url = "/a/fav",
                        title = "Fav Anime",
                        favorite = true,
                    ),
                )
                // Non-library watched anime (for readEntries)
                val nonLibAnimeId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 55L,
                        url = "/a/nonlib",
                        title = "Watched Non-Lib",
                        favorite = false,
                    ),
                )
                db.upsertEpisodesByAnimeId(
                    nonLibAnimeId,
                    listOf(EpisodeItem(animeId = nonLibAnimeId, url = "/ep/1", name = "Ep 1", seen = true)),
                )
                // Non-library read manga (for readEntries)
                val nonLibMangaId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 56L,
                        url = "/m/nonlib",
                        title = "Read Non-Lib",
                        favorite = false,
                    ),
                )
                db.upsertChaptersByMangaId(
                    nonLibMangaId,
                    listOf(ChapterItem(mangaId = nonLibMangaId, url = "/ch/1", name = "Ch 1", read = true)),
                )
                // Installed extension APK
                srcExtras.upsertInstalledExtension(
                    InstalledExtensionRecord(
                        mediaType = MediaType.ANIME,
                        pkgName = "eu.kanade.tachiyomi.animeextension.en.sample",
                        name = "Sample Ext",
                        versionName = "1.0.0",
                        versionCode = 1L,
                        lang = "en",
                        nsfw = false,
                        apkPath = fakeApk.absolutePath,
                    ),
                )

                // Default AndroidBackupOptions: readEntries=true, appSettings=true, sourceSettings=true, privateSettings=false, extensions=false
                val defaultSummary = BackupManager.exportBackup(
                    targetFile = defaultBackupFile,
                    sqlDelight = db,
                    extrasStore = srcExtras,
                    options = AndroidBackupOptions(),
                    settingsStore = srcSettings,
                    extensionPrefsDir = srcPrefsDir,
                )
                defaultSummary.animeExported shouldBe 2
                defaultSummary.mangaExported shouldBe 1
                defaultSummary.extensionsExported shouldBe 0

                // readEntries=false excludes non-library watched/read entries
                val libOnlySummary = BackupManager.exportBackup(
                    targetFile = libraryOnlyBackupFile,
                    sqlDelight = db,
                    extrasStore = srcExtras,
                    options = AndroidBackupOptions(readEntries = false),
                    settingsStore = srcSettings,
                    extensionPrefsDir = srcPrefsDir,
                )
                libOnlySummary.animeExported shouldBe 1
                libOnlySummary.mangaExported shouldBe 0

                // privateSettings=true + extensions=true includes secrets & APK bytes
                val privateSummary = BackupManager.exportBackup(
                    targetFile = fullPrivateBackupFile,
                    sqlDelight = db,
                    extrasStore = srcExtras,
                    options = AndroidBackupOptions(privateSettings = true, extensions = true),
                    settingsStore = srcSettings,
                    extensionPrefsDir = srcPrefsDir,
                )
                privateSummary.extensionsExported shouldBe 1
            }
        }

        // Verify default backup scrubbed secrets & private source pref
        val defaultPayload = androidProto.decodeFromByteArray<Backup>(gunzip(defaultBackupFile))
        val defaultJson = (
            defaultPayload.backupPreferences.single {
                it.key == "desktop_app_settings_json"
            }.value as StringPreferenceValue
            ).value
        defaultJson.contains("secret-anilist") shouldBe false
        defaultJson.contains("secret-gdrive") shouldBe false
        defaultJson.contains("secret-torrent-pass") shouldBe false
        defaultJson.contains("secret-pin-hash") shouldBe false
        val defaultSourceKeys = defaultPayload.backupSourcePreferences.single().prefs.map { it.key }
        defaultSourceKeys shouldBe listOf("preferred_quality")

        // Verify private+extensions backup preserved secrets & restores APK bytes when RestoreOptions(extensions = true)
        val privatePayload = androidProto.decodeFromByteArray<Backup>(gunzip(fullPrivateBackupFile))
        val privateJson = (
            privatePayload.backupPreferences.single {
                it.key == "desktop_app_settings_json"
            }.value as StringPreferenceValue
            ).value
        privateJson.contains("secret-anilist") shouldBe true
        privateJson.contains("secret-torrent-pass") shouldBe true
        val privateSourceKeys = privatePayload.backupSourcePreferences.single().prefs.map { it.key }
        privateSourceKeys shouldContainExactlyInAnyOrder listOf("preferred_quality", privateKey)
        privatePayload.backupExtensions.single().pkgName shouldBe "eu.kanade.tachiyomi.animeextension.en.sample"

        val dstDir = File(tempDir, "dst_ext").apply { mkdirs() }
        val dstExtras = DesktopExtrasStore(File(dstDir, "desktop_extras.db"))
        val dstExtensionsDir = File(tempDir, "restored_apks")
        val dstSettings = SettingsStore(File(tempDir, "dst_settings.json"))
        AndroidSqlDelightStore(dstDir).use { dstDb ->
            dstExtras.use {
                val res = BackupManager.importBackup(
                    file = fullPrivateBackupFile,
                    sqlDelight = dstDb,
                    extrasStore = dstExtras,
                    options = AndroidRestoreOptions(extensions = true),
                    settingsStore = dstSettings,
                    extensionsDir = dstExtensionsDir,
                )
                res.extensionsImported shouldBe 1
                res.settingsRestored shouldBe true
                dstSettings.current.appExtra.anilistToken shouldBe "secret-anilist"
                val restoredApk = File(dstExtensionsDir, "eu.kanade.tachiyomi.animeextension.en.sample.apk")
                restoredApk.isFile shouldBe true
                restoredApk.readBytes().contentEquals(fakeApk.readBytes()) shouldBe true
            }
        }
    }

    @Test
    fun `real local auto backup imports and re-exports bidirectionally on read-only copy`(
        @TempDir tempDir: File,
    ) = runBlocking {
        val localAppData = System.getenv("LOCALAPPDATA")
        Assumptions.assumeTrue(!localAppData.isNullOrBlank(), "LOCALAPPDATA not set")
        val autoDir = File(localAppData, "Animetail/backups/auto")
        val newestReal = autoDir.listFiles { f -> f.isFile && f.name.endsWith(".tachibk", ignoreCase = true) }
            ?.maxByOrNull { it.lastModified() }
        Assumptions.assumeTrue(newestReal != null && newestReal.length() > 0L, "No local auto .tachibk found")

        val originalLength = newestReal!!.length()
        val originalMtime = newestReal.lastModified()

        // Always work on an isolated read-only copy in tempDir; NEVER modify the original!
        val copyFile = File(tempDir, newestReal.name)
        Files.copy(newestReal.toPath(), copyFile.toPath(), StandardCopyOption.REPLACE_EXISTING)

        val decodedOriginal = BackupManager.decodeBackupBytes(copyFile.readBytes())
        val preview = BackupManager.inspectBackup(copyFile)
        preview.animeCount shouldBe decodedOriginal.backupAnime.size
        preview.mangaCount shouldBe decodedOriginal.backupManga.size

        val dbDir = File(tempDir, "real_restore_db").apply { mkdirs() }
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val settingsStore = SettingsStore(File(tempDir, "real_settings.json"))
        val prefsDir = File(tempDir, "real_source_prefs")
        val reexportedFile = File(tempDir, "reexported_android_1to1.tachibk")

        AndroidSqlDelightStore(dbDir).use { db ->
            extras.use {
                val imported = BackupManager.importBackup(
                    file = copyFile,
                    sqlDelight = db,
                    extrasStore = extras,
                    options = AndroidRestoreOptions(),
                    settingsStore = settingsStore,
                    extensionPrefsDir = prefsDir,
                )
                imported.animeImported shouldBe decodedOriginal.backupAnime.size
                imported.mangaImported shouldBe decodedOriginal.backupManga.size

                val exported = BackupManager.exportBackup(
                    targetFile = reexportedFile,
                    sqlDelight = db,
                    extrasStore = extras,
                    options = AndroidBackupOptions(),
                    settingsStore = settingsStore,
                    extensionPrefsDir = prefsDir,
                )
                exported.settingsExported shouldBe true
            }
        }

        // Re-exported file MUST decode strictly with Android's ProtoBuf & BackupDecoder (sealed PreferenceValue, zero fallback)
        val redecodedByAndroid = androidProto.decodeFromByteArray<Backup>(gunzip(reexportedFile))
        redecodedByAndroid.isLegacy shouldBe false
        val decoder = BackupDecoder(androidProto)
        val redecodedMeta = decoder.decodeMetadata(reexportedFile)
        redecodedMeta.animeCount shouldBe redecodedByAndroid.backupAnime.size
        redecodedMeta.mangaCount shouldBe redecodedByAndroid.backupManga.size
        redecodedByAndroid.backupPreferences.any {
            it.key == "desktop_app_settings_json" && it.value is StringPreferenceValue
        } shouldBe true

        // Verify original real backup file was completely untouched
        newestReal.length() shouldBe originalLength
        newestReal.lastModified() shouldBe originalMtime
    }
}
