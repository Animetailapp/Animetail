package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.download.DownloadManager
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.storage.StorageScreenState
import eu.kanade.tachiyomi.data.backup.BackupDecoder
import eu.kanade.tachiyomi.data.backup.BackupFileValidator
import eu.kanade.tachiyomi.data.backup.BackupNotificationEvent
import eu.kanade.tachiyomi.data.backup.BackupNotifier
import eu.kanade.tachiyomi.data.backup.create.BackupCreateJob
import eu.kanade.tachiyomi.data.backup.create.BackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeBackupSourceData
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeCategoriesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeSourcesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.CustomButtonBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.ExtensionStoresBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.ExtensionsBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaBackupSourceData
import eu.kanade.tachiyomi.data.backup.create.creators.MangaCategoriesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaSourcesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.PreferenceBackupCreator
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.restore.BackupRestoreJob
import eu.kanade.tachiyomi.data.backup.restore.BackupRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.AnimeCategoriesRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.AnimeRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.CustomButtonRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.ExtensionStoreRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.ExtensionsRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.MangaCategoriesRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.MangaRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.PreferenceRestorer
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.data.sync.SyncManager
import eu.kanade.tachiyomi.data.sync.SyncNotificationState
import eu.kanade.tachiyomi.data.sync.SyncNotifier
import eu.kanade.tachiyomi.data.sync.models.SyncTriggerOptions
import eu.kanade.tachiyomi.data.sync.service.GoogleDriveSyncService
import eu.kanade.tachiyomi.data.sync.service.SyncService
import eu.kanade.tachiyomi.data.sync.service.SyncYomiSyncService
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.storage.anime.AnimeStorageViewModel
import eu.kanade.tachiyomi.ui.storage.manga.MangaStorageViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import mihon.domain.extension.model.ExtensionStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow8BackupSyncStorageWiringTest {

    @Test
    fun appGraphResolvesAllFlow8BackupSyncAndStorageBindings() {
        val tempRoot = Files.createTempDirectory("animetail-flow8-di").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extManager = ExtensionManager(
                paths = paths,
                sqlDelight = db,
                extrasStore = extras,
                localAnimeDirProvider = { paths.localAnimeDir },
                localMangaDirProvider = { paths.localMangaDir },
            )
            val networkHelper = Injekt.get<NetworkHelper>()
            val downloadManager = DownloadManager(
                scope = scope,
                paths = paths,
                settingsStore = settingsStore,
                sqlDelight = db,
                extrasStore = extras,
                extensionManager = extManager,
                client = networkHelper.client,
            )
            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = db,
                extrasStore = extras,
                settingsStore = settingsStore,
                extensionManager = extManager,
                networkHelper = networkHelper,
                json = Injekt.get<Json>(),
                scope = scope,
                downloadManager = downloadManager,
            )

            // Core backup singletons
            assertNotNull(AppGraph.resolve<BackupNotifier>())
            assertNotNull(AppGraph.resolve<BackupDecoder>())
            assertNotNull(AppGraph.resolve<BackupFileValidator>())
            assertNotNull(AppGraph.resolve<BackupCreator>())
            assertNotNull(AppGraph.resolve<BackupCreateJob>())
            assertNotNull(AppGraph.resolve<BackupRestorer>())
            assertNotNull(AppGraph.resolve<BackupRestoreJob>())

            // 10 backup creators
            assertNotNull(AppGraph.resolve<AnimeBackupCreator>())
            assertNotNull(AppGraph.resolve<MangaBackupCreator>())
            assertNotNull(AppGraph.resolve<AnimeCategoriesBackupCreator>())
            assertNotNull(AppGraph.resolve<MangaCategoriesBackupCreator>())
            assertNotNull(AppGraph.resolve<AnimeSourcesBackupCreator>())
            assertNotNull(AppGraph.resolve<MangaSourcesBackupCreator>())
            assertNotNull(AppGraph.resolve<CustomButtonBackupCreator>())
            assertNotNull(AppGraph.resolve<ExtensionsBackupCreator>())
            assertNotNull(AppGraph.resolve<ExtensionStoresBackupCreator>())
            assertNotNull(AppGraph.resolve<PreferenceBackupCreator>())

            // 8 backup restorers
            assertNotNull(AppGraph.resolve<AnimeRestorer>())
            assertNotNull(AppGraph.resolve<MangaRestorer>())
            assertNotNull(AppGraph.resolve<AnimeCategoriesRestorer>())
            assertNotNull(AppGraph.resolve<MangaCategoriesRestorer>())
            assertNotNull(AppGraph.resolve<CustomButtonRestorer>())
            assertNotNull(AppGraph.resolve<ExtensionsRestorer>())
            assertNotNull(AppGraph.resolve<ExtensionStoreRestorer>())
            assertNotNull(AppGraph.resolve<PreferenceRestorer>())

            // Sync singletons
            assertNotNull(AppGraph.resolve<SyncNotifier>())
            assertNotNull(AppGraph.resolve<SyncYomiSyncService>())
            assertNotNull(AppGraph.resolve<GoogleDriveSyncService>())
            assertNotNull(AppGraph.resolve<SyncManager>())
            assertNotNull(AppGraph.resolve<SyncDataJob>())

            // Storage ViewModels
            val factory = AppGraph.resolve<MihonViewModelFactory>()
            assertNotNull(factory.create<AnimeStorageViewModel>())
            assertNotNull(factory.create<MangaStorageViewModel>())
            downloadManager.shutdown()
        } finally {
            scope.cancel()
            db.close()
            extras.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun backupRoundTripValidationJobsAndPreferencesWorkEndToEnd() = runBlocking {
        val tempDir = Files.createTempDirectory("animetail-flow8-backup").toFile()
        try {
            val proto = ProtoBuf { encodeDefaults = false }
            val events = mutableListOf<BackupNotificationEvent>()
            val notifier = BackupNotifier { events += it }
            val creator = BackupCreator(proto)
            val decoder = BackupDecoder(proto)
            val restorer = BackupRestorer(decoder, notifier)
            val validator = BackupFileValidator(
                backupDecoder = decoder,
                mangaSourceExists = { it == 11L },
                animeSourceExists = { it == 22L },
                trackerInfo = { id ->
                    when (id) {
                        1L -> "MyAnimeList" to true
                        2L -> "AniList" to false
                        else -> null
                    }
                },
            )

            val animeCat = Category(id = 7L, name = "Airing", order = 1L, flags = 0L, hidden = false)
            val mangaCat = Category(id = 8L, name = "Reading", order = 2L, flags = 0L, hidden = false)
            val backupAnime = AnimeBackupCreator().backupAnime(
                AnimeBackupSourceData(
                    anime = Anime.create().copy(source = 22L, url = "/anime/test", ogTitle = "Test Anime"),
                    categoryIds = listOf(7L),
                    tracks = listOf(
                        AnimeTrack(
                            id = 1L,
                            animeId = 1L,
                            trackerId = 2L,
                            remoteId = 100L,
                            libraryId = null,
                            title = "Test Anime",
                            lastEpisodeSeen = 1.0,
                            totalEpisodes = 12L,
                            status = 1L,
                            score = 8.0,
                            remoteUrl = "",
                            startDate = 0L,
                            finishDate = 0L,
                            private = false,
                        ),
                    ),
                ),
            )
            val backupManga = MangaBackupCreator().backupManga(
                MangaBackupSourceData(
                    manga = Manga.create().copy(source = 99L, url = "/manga/test", ogTitle = "Test Manga"),
                    categoryIds = listOf(8L),
                    tracks = listOf(
                        MangaTrack(
                            id = 1L,
                            mangaId = 1L,
                            trackerId = 1L,
                            remoteId = 200L,
                            libraryId = null,
                            title = "Test Manga",
                            lastChapterRead = 3.0,
                            totalChapters = 50L,
                            status = 1L,
                            score = 9.0,
                            remoteUrl = "",
                            startDate = 0L,
                            finishDate = 0L,
                            private = false,
                        ),
                    ),
                ),
            )
            val buttons = CustomButtonBackupCreator().invoke(
                listOf(CustomButton(1L, "Skip OP", true, 0L, "seek 85", "", "")),
            )
            val stores = ExtensionStoresBackupCreator().invoke(
                listOf(
                    ExtensionStore(
                        indexUrl = "https://example.com/index.min.json",
                        name = "Example Store",
                        badgeLabel = "EX",
                        signingKey = "abc",
                        contact = ExtensionStore.Contact("https://example.com", null),
                        isLegacy = false,
                    ),
                ),
            )
            val prefs = PreferenceBackupCreator().createApp(
                preferences = mapOf(
                    "int_k" to 42,
                    "long_k" to 99L,
                    "float_k" to 1.5f,
                    "str_k" to "hello",
                    "bool_k" to true,
                    "set_k" to setOf("a", "b"),
                    "secret_token" to "hidden",
                ),
                includePrivateSettings = false,
                privateKeys = setOf("secret_token"),
            )
            assertEquals(6, prefs.size)
            val decodedPrefs = PreferenceRestorer().decodePreferences(prefs)
            assertEquals(42, decodedPrefs["int_k"])
            assertEquals(99L, decodedPrefs["long_k"])
            assertEquals(1.5f, decodedPrefs["float_k"])
            assertEquals("hello", decodedPrefs["str_k"])
            assertEquals(true, decodedPrefs["bool_k"])
            assertEquals(setOf("a", "b"), decodedPrefs["set_k"])
            assertFalse(decodedPrefs.containsKey("secret_token"))

            val withPrivate = PreferenceBackupCreator().createApp(
                preferences = mapOf("secret_token" to "visible"),
                includePrivateSettings = true,
                privateKeys = setOf("secret_token"),
            )
            assertEquals(1, withPrivate.size)

            val metadata = Backup(
                backupAnimeCategories = AnimeCategoriesBackupCreator().invoke(listOf(animeCat)),
                backupCategories = MangaCategoriesBackupCreator().invoke(listOf(mangaCat)),
                backupAnimeSources = AnimeSourcesBackupCreator().invoke(setOf(22L)) { "AnimeSrc" },
                backupSources = MangaSourcesBackupCreator().invoke(setOf(99L)) { "MissingMangaSrc" },
                backupCustomButton = buttons,
                backupAnimeExtensionStore = stores,
                backupPreferences = prefs,
                isLegacy = false,
            )

            // Round-trip both gzip and uncompressed
            for (gzip in listOf(true, false)) {
                val file = File(tempDir, "backup_gz_$gzip.tachibk")
                creator.createBackup(file, listOf(backupManga), listOf(backupAnime), metadata, compressGzip = gzip)
                val meta = decoder.decodeMetadata(file)
                assertEquals(1, meta.mangaCount)
                assertEquals(1, meta.animeCount)
                assertEquals(1, decoder.decodeMangaEntries(file).toList().size)
                assertEquals(1, decoder.decodeAnimeEntries(file).toList().size)

                val validation = validator.validate(file)
                assertEquals(listOf("MissingMangaSrc"), validation.missingSources)
                assertEquals(listOf("AniList"), validation.missingTrackers)

                val restoredTitles = mutableListOf<String>()
                var restoredCatMap = emptyMap<Long, Long>()
                val summary = restorer.restore(
                    file = file,
                    onMetadata = { b ->
                        restoredCatMap = AnimeCategoriesRestorer().mergeCategories(
                            b.backupAnimeCategories,
                            emptyList(),
                        ) { 50L }
                        assertEquals(1, CustomButtonRestorer().restore(b.backupCustomButton, emptyList()) { })
                        assertEquals(1, ExtensionStoreRestorer().restore(b.backupAnimeExtensionStore, emptyList()) { })
                    },
                    onManga = { restoredTitles += it.title },
                    onAnime = { a ->
                        AnimeRestorer().restore(a, restoredCatMap) { payload ->
                            assertEquals(listOf(50L), payload.categoryIds)
                            restoredTitles += payload.anime.title
                        }
                    },
                )
                assertEquals(1, summary.mangaRestored)
                assertEquals(1, summary.animeRestored)
                assertTrue(summary.errors.isEmpty())
                assertEquals(listOf("Test Manga", "Test Anime"), restoredTitles)
            }

            // BackupCreateJob & BackupRestoreJob notifier transitions
            val createJob = BackupCreateJob(notifier)
            val created = createJob.run(tempDir) { out ->
                creator.createBackup(out, listOf(backupManga), listOf(backupAnime), metadata)
            }
            assertTrue(created.isSuccess)
            val restoreJob = BackupRestoreJob(notifier)
            val restoreOk = restoreJob.run(created.getOrThrow()) { f -> restorer.restore(f) }
            assertTrue(restoreOk.isSuccess)
            val restoreFail = restoreJob.run(File(tempDir, "missing.tachibk")) { f -> restorer.restore(f) }
            assertTrue(restoreFail.isFailure)
            assertTrue(events.any { it.title == "Backup created" })
            assertTrue(events.any { it.title == "Restore complete" })
            assertTrue(events.any { it.title == "Restore failed" && it.isError })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun syncManagerJobNotifierAndTriggerOptionsWork() = runBlocking {
        val notifier = SyncNotifier()
        assertEquals(SyncNotificationState.Idle, notifier.state.value)
        notifier.showStarted("SyncYomi")
        assertEquals(SyncNotificationState.Running("SyncYomi"), notifier.state.value)
        notifier.showSuccess("ok")
        assertEquals(SyncNotificationState.Completed("ok"), notifier.state.value)
        notifier.showError("boom")
        assertEquals(SyncNotificationState.Failed("boom"), notifier.state.value)
        notifier.clear()
        assertEquals(SyncNotificationState.Idle, notifier.state.value)

        // Empty manager fails cleanly
        assertTrue(SyncManager().syncActiveService().isFailure)

        val fakeService = object : SyncService {
            override val name: String = "FakeSync"
            override suspend fun sync(): Result<String> {
                assertTrue(SyncDataJob.isRunning.value)
                return Result.success("synced-ok")
            }
        }
        val manager = SyncManager(services = listOf(fakeService), activeIndexProvider = { 0 })
        val result = SyncDataJob.run(manager)
        assertEquals("synced-ok", result.getOrThrow())
        assertFalse(SyncDataJob.isRunning.value)

        val triggers = SyncTriggerOptions(
            syncOnChapterRead = true,
            syncOnEpisodeOpen = true,
            syncOnLibraryUpdate = false,
            syncAfterLibraryUpdate = true,
        )
        assertTrue(triggers.anyEnabled())
        assertEquals(triggers, SyncTriggerOptions.fromBooleanArray(triggers.asBooleanArray()))
        assertFalse(SyncTriggerOptions(syncOnLibraryUpdate = true, syncAfterLibraryUpdate = true).anyEnabled())
    }

    @Test
    fun storageViewModelsFilterCategoriesAndDeleteEntries() {
        val tempRoot = Files.createTempDirectory("animetail-flow8-storage").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        try {
            val animeCatId = db.upsertCategory(MediaType.ANIME, "Watching", 1L, 0L)
            val mangaCatId = db.upsertCategory(MediaType.MANGA, "Favorites", 1L, 0L)
            val animeId = db.upsertEntry(
                MediaEntry(mediaType = MediaType.ANIME, sourceId = 1L, url = "/a1", title = "Anime One"),
            )
            val mangaId = db.upsertEntry(
                MediaEntry(mediaType = MediaType.MANGA, sourceId = 2L, url = "/m1", title = "Manga One"),
            )
            val deletedIds = mutableListOf<Long>()

            val animeVm = AnimeStorageViewModel(
                sqlDelight = db,
                itemsProvider = { cat ->
                    if (cat.id == -1L || cat.id == animeCatId) {
                        listOf(
                            eu.kanade.presentation.more.storage.StorageItem(
                                id = animeId,
                                title = "Anime One",
                                size = 1024L,
                                thumbnail = null,
                                entriesCount = 2,
                                color = androidx.compose.ui.graphics.Color.Blue,
                            ),
                        )
                    } else {
                        emptyList()
                    }
                },
                onDeleteEntry = { deletedIds += it },
            )
            val animeState = animeVm.state.value as StorageScreenState.Success
            assertEquals(-1L, animeState.selectedCategory.id)
            assertTrue(animeState.categories.any { it.id == animeCatId })
            assertEquals(1, animeState.items.size)

            animeVm.setSelectedCategory(Category(id = 999L, name = "Empty", order = 9L, flags = 0L, hidden = false))
            assertTrue((animeVm.state.value as StorageScreenState.Success).items.isEmpty())

            animeVm.delete(animeId)
            assertEquals(listOf(animeId), deletedIds)

            val mangaVm = MangaStorageViewModel(
                sqlDelight = db,
                itemsProvider = { cat ->
                    if (cat.id == -1L || cat.id == mangaCatId) {
                        listOf(
                            eu.kanade.presentation.more.storage.StorageItem(
                                id = mangaId,
                                title = "Manga One",
                                size = 2048L,
                                thumbnail = null,
                                entriesCount = 5,
                                color = androidx.compose.ui.graphics.Color.Green,
                            ),
                        )
                    } else {
                        emptyList()
                    }
                },
                onDeleteEntry = { deletedIds += it },
            )
            val mangaState = mangaVm.state.value as StorageScreenState.Success
            assertTrue(mangaState.categories.any { it.id == mangaCatId })
            assertEquals("Manga One", mangaState.items.single().title)
            mangaVm.delete(mangaId)
            assertEquals(listOf(animeId, mangaId), deletedIds)
        } finally {
            db.close()
            extras.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun appStateExposesFlow8ServicesAndLegacyBackupParity() {
        val tempRoot = Files.createTempDirectory("animetail-flow8-appstate").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val paths = AppPaths(tempRoot)
        InjektBootstrap.init(paths)
        val settingsStore = SettingsStore(paths.settingsFile)
        val appState = DesktopAppState(paths, settingsStore, db, extras)
        try {
            assertNotNull(appState.backupNotifier)
            assertNotNull(appState.backupDecoder)
            assertNotNull(appState.backupFileValidator)
            assertNotNull(appState.backupCreator)
            assertNotNull(appState.backupCreateJob)
            assertNotNull(appState.backupRestorer)
            assertNotNull(appState.backupRestoreJob)
            assertNotNull(appState.syncNotifier)
            assertNotNull(appState.syncYomiService)
            assertNotNull(appState.gdriveSyncService)
            assertNotNull(appState.syncManager)
            assertNotNull(appState.createAnimeStorageViewModel())
            assertNotNull(appState.createMangaStorageViewModel())

            // Legacy BackupManager export/inspect still works alongside Flow 8 bindings
            db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 10L,
                    url = "/legacy/anime",
                    title = "Legacy Anime",
                    favorite = true,
                ),
            )
            val outFile = File(tempRoot, "legacy.tachibk")
            val exported = BackupManager.exportBackup(outFile, db, extras)
            assertEquals(1, exported.animeExported)
            val preview = BackupManager.inspectBackup(outFile)
            assertEquals(1, preview.animeCount)
        } finally {
            appState.shutdown()
            tempRoot.deleteRecursively()
        }
    }
}
