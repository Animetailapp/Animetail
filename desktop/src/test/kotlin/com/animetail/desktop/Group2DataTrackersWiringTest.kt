package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.DownloadQueueEntity
import com.animetail.desktop.data.EntryExtrasRecord
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.InstalledExtensionRecord
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LibraryUpdater
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.tachiyomi.animesource.model.HttpServer
import eu.kanade.tachiyomi.data.export.ExportOptions
import eu.kanade.tachiyomi.data.export.LibraryExporter
import eu.kanade.tachiyomi.data.library.LibraryJobCanceller
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.library.LibraryJobState
import eu.kanade.tachiyomi.data.library.LibraryUpdateErrorLog
import eu.kanade.tachiyomi.data.library.UpdatingEntries
import eu.kanade.tachiyomi.data.library.isExpectedReleaseDay
import eu.kanade.tachiyomi.data.library.isNothingDue
import eu.kanade.tachiyomi.data.player.service.HttpServerService
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.data.saver.ImageSaver
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.data.track.BaseTracker
import eu.kanade.tachiyomi.data.track.TrackStatus
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.buildAndroidTrackers
import eu.kanade.tachiyomi.data.updater.AppUpdateChecker
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.data.entries.anime.AnimeRepositoryImpl
import tachiyomi.data.entries.manga.MangaRepositoryImpl
import tachiyomi.data.history.anime.AnimeHistoryRepositoryImpl
import tachiyomi.data.history.manga.MangaHistoryRepositoryImpl
import tachiyomi.data.items.chapter.ChapterRepositoryImpl
import tachiyomi.data.items.episode.EpisodeRepositoryImpl
import tachiyomi.data.source.anime.FeedSavedSearchRepositoryImpl
import tachiyomi.data.source.anime.SavedSearchRepositoryImpl
import tachiyomi.data.track.anime.AnimeTrackRepositoryImpl
import tachiyomi.data.track.manga.MangaTrackRepositoryImpl
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneOffset

class Group2DataTrackersWiringTest {

    @Test
    fun group2aLibraryHelpersExporterSaverUpdaterAndServicesWork() {
        val tempRoot = Files.createTempDirectory("animetail-g2a-").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extensionManager = ExtensionManager(paths, db, extras, { paths.localAnimeDir }, { paths.localMangaDir })
            val networkHelper = Injekt.get<NetworkHelper>()
            val json = Injekt.get<Json>()
            AppGraph.reinitializeForTest(paths, db, extras, settingsStore, extensionManager, networkHelper, json, scope)

            // DI singletons registered in Group 2A
            val exporter = AppGraph.resolve<LibraryExporter>()
            val updateChecker = AppGraph.resolve<AppUpdateChecker>()
            val imageSaver = AppGraph.resolve<ImageSaver>()
            val torrentService = AppGraph.resolve<TorrentServerService>()
            val httpService = AppGraph.resolve<HttpServerService>()
            val leases = AppGraph.resolve<SourceServerLeases>()
            assertNotNull(torrentService)
            assertNotNull(httpService)
            assertNotNull(leases)

            // LibraryExporter CSV export
            val animeId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 10L,
                    url = "/anime/g2a",
                    title = "Group2 Anime",
                    author = "Author A",
                    artist = "Studio A",
                    favorite = true,
                ),
            )
            val csvFile = File(tempRoot, "exports/library.csv")
            val exported = exporter.exportCsv(csvFile, ExportOptions(mediaType = MediaType.ANIME))
            assertEquals(1, exported)
            val csvLines = csvFile.readLines(Charsets.UTF_8)
            assertEquals("media_type,title,author,artist", csvLines[0])
            assertTrue(csvLines[1].contains("Group2 Anime"))

            // AppUpdateChecker version comparison
            assertTrue(updateChecker.isNewerVersion("0.22.0", "0.21.2"))
            assertFalse(updateChecker.isNewerVersion("0.21.2", "0.21.2"))

            // ImageSaver sanitization + collision avoidance
            val outDir = File(tempRoot, "pictures")
            val firstSaved = imageSaver.saveImage("cover:test?.png", ByteArrayInputStream(byteArrayOf(1, 2, 3)), outDir)
            val secondSaved = imageSaver.saveImage(
                "cover:test?.png",
                ByteArrayInputStream(byteArrayOf(4, 5, 6)),
                outDir,
            )
            assertTrue(firstSaved.exists())
            assertTrue(secondSaved.exists())
            assertTrue(firstSaved.name != secondSaved.name)

            // HttpServerService + SourceServerLeases ref-counting
            var starts = 0
            var stops = 0
            val fakeServer = object : HttpServer {
                override val port: Int = 18080
                override fun start() {
                    starts++
                }
                override fun stop() {
                    stops++
                }
            }
            val extraHolder = Any()
            assertEquals(18080, httpService.start(fakeServer))
            assertTrue(httpService.isRunning)
            assertEquals(18080, SourceServerLeases.acquire(extraHolder, fakeServer))
            assertEquals(1, starts)
            httpService.stop()
            assertEquals(0, stops)
            SourceServerLeases.release(extraHolder)
            assertEquals(1, stops)

            // Library helpers: ExpectedReleaseDay, NothingDue, LibraryJobProgress, UpdatingEntries, ErrorLog, Canceller
            val today = LocalDate.of(2026, 12, 28)
            val sevenDaysAgo = today.minusDays(7).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            assertTrue(isExpectedReleaseDay(sevenDaysAgo, interval = 7, today = today, zone = ZoneOffset.UTC))
            assertEquals(
                isExpectedReleaseDay(sevenDaysAgo, interval = 7, today = today, zone = ZoneOffset.UTC),
                SmartUpdateSchedule.isExpectedReleaseDay(sevenDaysAgo, 7, today, ZoneOffset.UTC),
            )
            assertTrue(isNothingDue(queuedCount = 0, skippedByReleasePeriod = 3))
            assertFalse(isNothingDue(queuedCount = 1, skippedByReleasePeriod = 3))
            assertTrue(SmartUpdateSchedule.isNothingDue(0, 3))

            val progress = LibraryJobProgress()
            progress.update(LibraryJobState(isRunning = true, mediaType = MediaType.ANIME, current = 1, total = 2))
            assertTrue(progress.state.value.isRunning)
            progress.emitNothingDue(MediaType.ANIME)
            assertEquals(MediaType.ANIME, progress.nothingDue.value)
            progress.clearNothingDue()
            assertNull(progress.nothingDue.value)

            val updating = UpdatingEntries()
            updating.add(animeId)
            assertTrue(animeId in updating)
            updating.remove(animeId)
            assertFalse(animeId in updating)

            LibraryUpdateErrorLog(extras).record(
                entryId = animeId,
                entryTitle = "Group2 Anime",
                mediaType = MediaType.ANIME,
                sourceId = 10L,
                error = IllegalStateException("boom"),
            )
            assertTrue(extras.getLibraryUpdateErrors().any { it.entryId == animeId && it.message == "boom" })

            val updater = LibraryUpdater(scope, db, extras, extensionManager)
            LibraryJobCanceller.cancel(updater)
            assertFalse(updater.jobProgress.state.value.isRunning)
        } finally {
            db.close()
            extras.close()
            scope.cancel()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun group2bAll16TrackersExtendBaseTrackerAndDesktopTrackerAdapterIsDeleted() {
        val tempRoot = Files.createTempDirectory("animetail-g2b-").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extensionManager = ExtensionManager(paths, db, extras, { paths.localAnimeDir }, { paths.localMangaDir })
            val networkHelper = Injekt.get<NetworkHelper>()
            val json = Injekt.get<Json>()
            AppGraph.reinitializeForTest(paths, db, extras, settingsStore, extensionManager, networkHelper, json, scope)

            val deps = AppGraph.resolve<TrackerDependencies>()
            val unified = AppGraph.resolve<UnifiedTrackerManager>()
            val trackers = buildAndroidTrackers(deps, unified)
            assertEquals(16, trackers.size)
            assertTrue(trackers.all { it is BaseTracker })

            // Ensure legacy DesktopTrackerAdapter class is gone
            val adapterExists = runCatching {
                Class.forName("eu.kanade.tachiyomi.data.track.DesktopTrackerAdapter")
            }.isSuccess
            assertFalse(adapterExists, "DesktopTrackerAdapter must be deleted")

            val mal = trackers.first { it.id == TrackerIds.MY_ANIME_LIST } as BaseTracker
            mal.saveCredentials("mal-user", "mal-secret")
            assertTrue(mal.isLoggedIn)
            assertEquals("mal-user", settingsStore.current.malUsername)
            assertEquals("mal-secret", settingsStore.current.malAccessToken)

            val malReloaded = buildAndroidTrackers(deps, unified).first {
                it.id == TrackerIds.MY_ANIME_LIST
            } as BaseTracker
            assertTrue(malReloaded.isLoggedIn)
            assertEquals("mal-user", malReloaded.getUsername())

            assertEquals(TrackStatus.WATCHING, TrackStatus.parseTrackerStatus(TrackerIds.MY_ANIME_LIST, 11L))
            assertEquals(TrackStatus.COMPLETED, TrackStatus.parseTrackerStatus(TrackerIds.ANILIST, 5L))

            mal.logout()
            assertFalse(mal.isLoggedIn)
            assertFalse(malReloaded.isLoggedIn)
        } finally {
            db.close()
            extras.close()
            scope.cancel()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun group2cDesktopExtrasStoreAndSqlDelightRepositoriesWork() = runBlocking {
        val tempRoot = Files.createTempDirectory("animetail-g2c-").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extrasFile = File(tempRoot, "desktop_extras.db")
        val extras = DesktopExtrasStore(extrasFile)
        try {
            val animeId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 7L,
                    url = "/anime/g2c",
                    title = "G2C Anime",
                    customTitle = "Custom G2C",
                    skipIntroLength = 90,
                    audioLanguage = "ja",
                    favorite = true,
                ),
            )
            val mangaId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 8L,
                    url = "/manga/g2c",
                    title = "G2C Manga",
                    favorite = true,
                ),
            )
            extras.upsertEntryExtras(
                EntryExtrasRecord(
                    mediaType = MediaType.ANIME,
                    sourceId = 7L,
                    url = "/anime/g2c",
                    customTitle = "Custom G2C",
                    skipIntroLength = 90,
                    audioLanguage = "ja",
                ),
            )
            db.upsertEpisodesByAnimeId(
                animeId,
                listOf(EpisodeItem(animeId = animeId, url = "/ep/1", name = "Episode 1", episodeNumber = 1.0)),
            )
            db.upsertChaptersByMangaId(
                mangaId,
                listOf(ChapterItem(mangaId = mangaId, url = "/ch/1", name = "Chapter 1", chapterNumber = 1.0)),
            )
            db.upsertHistory(MediaType.ANIME, 7L, "/anime/g2c", "/ep/1", System.currentTimeMillis())
            db.upsertHistory(MediaType.MANGA, 8L, "/manga/g2c", "/ch/1", System.currentTimeMillis())
            db.upsertTrack(
                7L,
                "/anime/g2c",
                TrackItem(
                    mediaType = MediaType.ANIME,
                    entryId = animeId,
                    trackerId = TrackerIds.ANILIST,
                    remoteId = 101L,
                    title = "G2C Anime",
                    progress = 1.0,
                    totalCount = 12L,
                    status = 1L,
                ),
            )
            db.upsertTrack(
                8L,
                "/manga/g2c",
                TrackItem(
                    mediaType = MediaType.MANGA,
                    entryId = mangaId,
                    trackerId = TrackerIds.ANILIST,
                    remoteId = 202L,
                    title = "G2C Manga",
                    progress = 1.0,
                    totalCount = 24L,
                    status = 1L,
                ),
            )
            extras.upsertInstalledExtension(
                InstalledExtensionRecord(
                    pkgName = "eu.kanade.tachiyomi.extension.en.sample",
                    mediaType = MediaType.MANGA,
                    name = "Sample Ext",
                    versionName = "1.0",
                    versionCode = 1L,
                    lang = "en",
                    nsfw = false,
                    apkPath = File(tempRoot, "sample.apk").absolutePath,
                ),
            )
            extras.insertLibraryUpdateError(animeId, "G2C Anime", MediaType.ANIME, 7L, "timeout")
            val feedId = extras.upsertFeedItem(
                FeedSavedSearchItem(mediaType = MediaType.ANIME, sourceId = 7L, name = "Top", global = true),
            )
            assertTrue(feedId > 0L)
            extras.upsertDownloadQueueItem(
                DownloadQueueEntity(
                    id = "dl-1",
                    mediaType = MediaType.ANIME,
                    entryId = animeId,
                    itemId = 1L,
                    entryTitle = "G2C Anime",
                    itemName = "Ep 1",
                    sourceId = 7L,
                    itemUrl = "/ep/1",
                ),
            )

            assertEquals(1, extras.getInstalledExtensions().size)
            assertEquals(1, extras.getLibraryUpdateErrors().size)
            assertEquals(1, extras.getFeedItems().size)
            assertEquals(1, extras.getDownloadQueue().size)
            val savedExtras = extras.getEntryExtras(MediaType.ANIME, 7L, "/anime/g2c")
            assertNotNull(savedExtras)
            assertEquals("Custom G2C", savedExtras?.customTitle)
            assertEquals(90, savedExtras?.skipIntroLength)
            assertEquals("ja", savedExtras?.audioLanguage)

            // Direct CRUD round-trip on EntryExtrasRecord
            extras.upsertEntryExtras(
                EntryExtrasRecord(
                    mediaType = MediaType.MANGA,
                    sourceId = 8L,
                    url = "/manga/g2c",
                    customTitle = "Custom Manga",
                ),
            )
            assertEquals("Custom Manga", extras.getEntryExtras(MediaType.MANGA, 8L, "/manga/g2c")?.customTitle)

            // Verify tachiyomi/data repositories backed by SQLDelight & dataPureJvm mappers
            assertEquals("Custom G2C", AnimeRepositoryImpl(db, extras).getAnimeById(animeId).title)
            assertEquals("Custom Manga", MangaRepositoryImpl(db, extras).getMangaById(mangaId).title)
            assertEquals(1, EpisodeRepositoryImpl(db).getEpisodeByAnimeId(animeId).size)
            assertEquals(1, ChapterRepositoryImpl(db).getChapterByMangaId(mangaId).size)
            assertEquals(1, AnimeHistoryRepositoryImpl(db).getAnimeHistory("").first().size)
            assertEquals(1, MangaHistoryRepositoryImpl(db).getMangaHistory("").first().size)
            assertEquals(1, AnimeTrackRepositoryImpl(db).getTracksByAnimeId(animeId).size)
            assertEquals(1, MangaTrackRepositoryImpl(db).getTracksByMangaId(mangaId).size)
            assertEquals(1, SavedSearchRepositoryImpl(extras).getBySourceId(7L).size)
            assertEquals(1, FeedSavedSearchRepositoryImpl(extras).getGlobal().size)
        } finally {
            extras.close()
            db.close()
            tempRoot.deleteRecursively()
        }
    }
}
