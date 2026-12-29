package com.animetail.desktop

import androidx.compose.ui.graphics.Color
import com.animetail.desktop.connections.DiscordRpcConfig
import com.animetail.desktop.connections.DiscordRpcService
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.track.UnifiedTrackerManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.domain.track.anime.interactor.AddAnimeTracks
import eu.kanade.domain.track.anime.interactor.RefreshAnimeTracks
import eu.kanade.domain.track.anime.interactor.SyncEpisodeProgressWithTrack
import eu.kanade.domain.track.anime.interactor.TrackEpisode
import eu.kanade.domain.track.anime.service.DelayedAnimeTrackingUpdateJob
import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.domain.track.manga.interactor.AddMangaTracks
import eu.kanade.domain.track.manga.interactor.RefreshMangaTracks
import eu.kanade.domain.track.manga.interactor.SyncChapterProgressWithTrack
import eu.kanade.domain.track.manga.interactor.TrackChapter
import eu.kanade.domain.track.manga.service.DelayedMangaTrackingUpdateJob
import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.presentation.track.anime.AnimeTrackSearchItem
import eu.kanade.presentation.track.anime.AnimeTrackUiEntry
import eu.kanade.presentation.track.manga.MangaTrackSearchItem
import eu.kanade.presentation.track.manga.MangaTrackUiEntry
import eu.kanade.tachiyomi.data.connections.ConnectionsManager
import eu.kanade.tachiyomi.data.connections.discord.Discord
import eu.kanade.tachiyomi.data.connections.discord.DiscordAccount
import eu.kanade.tachiyomi.data.connections.discord.DiscordRpcManager
import eu.kanade.tachiyomi.data.connections.discord.DiscordTokenStore
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.BaseTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.buildAndroidTrackers
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.data.track.anime.AnimeTrackRepositoryImpl
import tachiyomi.data.track.manga.MangaTrackRepositoryImpl
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow9TrackersConnectionsWiringTest {

    private val allTrackerIds = listOf(
        TrackerManager.MY_ANIME_LIST,
        TrackerManager.ANILIST,
        TrackerManager.KITSU,
        TrackerManager.SHIKIMORI,
        TrackerManager.BANGUMI,
        TrackerManager.KOMGA,
        TrackerManager.MANGA_UPDATES,
        TrackerManager.KAVITA,
        TrackerManager.SUWAYOMI,
        TrackerManager.HIKKA,
        TrackerManager.SIMKL,
        TrackerManager.TRAKT,
        TrackerManager.TMDB,
        TrackerManager.JELLYFIN,
        TrackerManager.COMICK,
        TrackerManager.MANGABAKA,
    )

    @Test
    fun appGraphResolvesAll16TrackersWithPersistentSettingsStoreCredentials() {
        val tempRoot = Files.createTempDirectory("animetail-flow9-trackers").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extensionManager = ExtensionManager(paths, db, extras, { paths.localAnimeDir }, { paths.localMangaDir })
            val networkHelper = Injekt.get<NetworkHelper>()
            val json = Injekt.get<Json>()
            AppGraph.reinitializeForTest(paths, db, extras, settingsStore, extensionManager, networkHelper, json, scope)

            val deps = AppGraph.resolve<TrackerDependencies>()
            val trackerManager = AppGraph.resolve<TrackerManager>()
            val unified = AppGraph.resolve<UnifiedTrackerManager>()

            assertEquals(16, trackerManager.trackers.size)
            assertEquals(16, allTrackerIds.toSet().size)
            allTrackerIds.forEach { id ->
                val tracker = trackerManager.get(id)
                assertNotNull(tracker, "Missing tracker id=$id in TrackerManager")
                assertTrue(tracker is BaseTracker, "Tracker id=$id should extend BaseTracker")
                assertTrue(tracker is AnimeTracker, "Tracker id=$id should implement AnimeTracker")
                assertTrue(tracker is MangaTracker, "Tracker id=$id should implement MangaTracker")
                assertFalse(tracker!!.isLoggedIn, "Tracker id=$id should start logged out")
            }

            // Credentials must persist in SettingsStore rather than BaseTracker's in-memory map
            val aniList = trackerManager.get(TrackerManager.ANILIST)!!
            aniList.saveCredentials(username = "desktop-user", password = "test-token-value")
            assertTrue(aniList.isLoggedIn)
            assertEquals("desktop-user", aniList.getUsername())
            assertEquals("test-token-value", aniList.getPassword())
            assertEquals("test-token-value", settingsStore.current.anilistToken)
            assertEquals("desktop-user", settingsStore.current.anilistUsername)

            // Fresh adapter over the same SettingsStore sees the persisted login immediately
            val freshAniList = buildAndroidTrackers(deps, unified).first { it.id == TrackerManager.ANILIST }
            assertTrue(freshAniList.isLoggedIn)
            assertEquals("desktop-user", freshAniList.getUsername())

            // Logout clears SettingsStore
            aniList.logout()
            assertFalse(aniList.isLoggedIn)
            assertEquals("", settingsStore.current.anilistToken)
            assertFalse(freshAniList.isLoggedIn)

            // Self-hosted tracker URL persistence check
            val komga = trackerManager.get(TrackerManager.KOMGA)!!
            komga.saveCredentials(username = "admin", password = "https://komga.local")
            assertTrue(komga.isLoggedIn)
            assertEquals("https://komga.local", settingsStore.current.komgaUrl)
            komga.logout()
            assertFalse(komga.isLoggedIn)
            assertEquals("", settingsStore.current.komgaUrl)
        } finally {
            scope.cancel()
            db.close()
            extras.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun connectionsManagerAndDiscordRpcManagerRouteAccountsAndLifecycle() {
        val tempRoot = Files.createTempDirectory("animetail-flow9-connections").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extensionManager = ExtensionManager(paths, db, extras, { paths.localAnimeDir }, { paths.localMangaDir })
            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = db,
                extrasStore = extras,
                settingsStore = settingsStore,
                extensionManager = extensionManager,
                networkHelper = Injekt.get(),
                json = Injekt.get(),
                scope = scope,
            )

            val connectionsManager = AppGraph.resolve<ConnectionsManager>()
            val discord = AppGraph.resolve<Discord>()
            val connectionsPreferences = AppGraph.resolve<ConnectionsPreferences>()

            assertSame(connectionsManager.discord, discord)
            assertSame(discord, connectionsManager.get(ConnectionsManager.DISCORD_ID))
            assertFalse(connectionsManager.hasLoggedServices())

            val account1 = DiscordAccount(
                id = "acct-1",
                username = "tester1",
                avatarUrl = null,
                token = "tok-1",
                refreshToken = "ref-1",
                expiresAt = System.currentTimeMillis() + 3600_000L,
                isActive = true,
            )
            val account2 = DiscordAccount(
                id = "acct-2",
                username = "tester2",
                avatarUrl = null,
                token = "tok-2",
                isActive = false,
            )
            discord.addAccount(account1)
            discord.addAccount(account2)
            assertEquals(2, discord.getAccounts().size)
            assertEquals("tok-1", connectionsPreferences.connectionsToken(discord).get())

            discord.setActiveAccount("acct-2")
            assertTrue(discord.getAccounts().first { it.id == "acct-2" }.isActive)
            assertFalse(discord.getAccounts().first { it.id == "acct-1" }.isActive)
            assertEquals("tok-2", connectionsPreferences.connectionsToken(discord).get())

            discord.updateToken("tok-2-new", "ref-2", System.currentTimeMillis() + 7200_000L)
            assertEquals("tok-2-new", connectionsPreferences.connectionsToken(discord).get())

            discord.removeAccount("acct-1")
            assertEquals(1, discord.getAccounts().size)

            // Attach DiscordRpcService and verify lifecycle routing + logout clears token store
            val rpcService = DiscordRpcService(
                scope = scope,
                configProvider = {
                    DiscordRpcConfig(
                        enabled = false,
                        useChapterTitle = false,
                        showProgress = false,
                        showTimestamps = false,
                        customMessage = "",
                        incognito = false,
                    )
                },
            )
            DiscordRpcManager.attach(rpcService)
            DiscordRpcManager.updateBrowsing("Library")
            DiscordRpcManager.clear()
            discord.logout()
            assertEquals("", connectionsPreferences.connectionsToken(discord).get())
            assertEquals(null, DiscordTokenStore.retrieve())
            DiscordRpcManager.attach(null)
        } finally {
            DiscordRpcManager.attach(null)
            scope.cancel()
            db.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun trackEpisodeTrackChapterAndDelayedJobsEnqueueAndFlushWhenTrackIdDiffersFromEntryId() = runBlocking {
        val tempRoot = Files.createTempDirectory("animetail-flow9-delayed").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
            val settingsStore = SettingsStore(paths.settingsFile)
            val extensionManager = ExtensionManager(paths, db, extras, { paths.localAnimeDir }, { paths.localMangaDir })
            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = db,
                extrasStore = extras,
                settingsStore = settingsStore,
                extensionManager = extensionManager,
                networkHelper = Injekt.get(),
                json = Injekt.get(),
                scope = scope,
            )

            val deps = AppGraph.resolve<TrackerDependencies>()
            val trackPrefs = AppGraph.resolve<TrackPreferences>()
            trackPrefs.autoUpdateTrack.set(true)

            val animeEntryId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 10L,
                    url = "/anime/delayed",
                    title = "Delayed Anime",
                    favorite = true,
                ),
            )
            // Insert a dummy manga entry first so the manga track row gets id != entry.id
            db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 20L,
                    url = "/manga/dummy",
                    title = "Dummy Manga",
                    favorite = false,
                ),
            )
            val mangaEntryId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 20L,
                    url = "/manga/delayed",
                    title = "Delayed Manga",
                    favorite = true,
                ),
            )

            val animeTrackRepo = AnimeTrackRepositoryImpl(db)
            val mangaTrackRepo = MangaTrackRepositoryImpl(db)

            val fakeTracker = FakeToggleableTracker(id = TrackerManager.ANILIST, name = "AniList", deps = deps)
            val fakeTrackerManager = TrackerManager(listOf(fakeTracker))

            animeTrackRepo.upsertAnime(
                AnimeTrack(
                    id = 0L,
                    animeId = animeEntryId,
                    trackerId = fakeTracker.id,
                    remoteId = 1001L,
                    libraryId = null,
                    title = "Delayed Anime",
                    lastEpisodeSeen = 1.0,
                    totalEpisodes = 12L,
                    status = 1L,
                    score = 0.0,
                    remoteUrl = "",
                    startDate = 0L,
                    finishDate = 0L,
                    private = false,
                ),
            )
            mangaTrackRepo.upsertManga(
                MangaTrack(
                    id = 0L,
                    mangaId = mangaEntryId,
                    trackerId = fakeTracker.id,
                    remoteId = 2002L,
                    libraryId = null,
                    title = "Delayed Manga",
                    lastChapterRead = 2.0,
                    totalChapters = 50L,
                    status = 1L,
                    score = 0.0,
                    remoteUrl = "",
                    startDate = 0L,
                    finishDate = 0L,
                    private = false,
                ),
            )
            val storedAnimeTrack = animeTrackRepo.getTracksByAnimeId(animeEntryId).single()
            val storedMangaTrack = mangaTrackRepo.getTracksByMangaId(mangaEntryId).single()

            val delayedAnimeStore = DelayedAnimeTrackingStore()
            val delayedMangaStore = DelayedMangaTrackingStore()
            val trackEpisode = TrackEpisode(trackPrefs, fakeTrackerManager, animeTrackRepo, delayedAnimeStore)
            val trackChapter = TrackChapter(trackPrefs, fakeTrackerManager, mangaTrackRepo, delayedMangaStore)
            val animeJob = DelayedAnimeTrackingUpdateJob(delayedAnimeStore, animeTrackRepo, fakeTrackerManager)
            val mangaJob = DelayedMangaTrackingUpdateJob(delayedMangaStore, mangaTrackRepo, fakeTrackerManager)

            // Offline: updates fail and enqueue into delayed stores
            fakeTracker.failUpdates = true
            trackEpisode.await(animeEntryId, 4.0)
            trackChapter.await(mangaEntryId, 7.0)
            assertEquals(listOf(storedAnimeTrack.id), delayedAnimeStore.getItems().map { it.trackId })
            assertEquals(4.0, delayedAnimeStore.getItems().single().lastEpisodeSeen)
            assertEquals(listOf(storedMangaTrack.id), delayedMangaStore.getItems().map { it.trackId })
            assertEquals(7.0, delayedMangaStore.getItems().single().lastChapterRead)

            // Back online: flush succeeds even when track.id != animeId / mangaId
            fakeTracker.failUpdates = false
            assertEquals(1, animeJob.flush())
            assertEquals(1, mangaJob.flush())
            assertTrue(delayedAnimeStore.getItems().isEmpty())
            assertTrue(delayedMangaStore.getItems().isEmpty())
            assertEquals(4.0, animeTrackRepo.getTracksByAnimeId(animeEntryId).single().lastEpisodeSeen)
            assertEquals(7.0, mangaTrackRepo.getTracksByMangaId(mangaEntryId).single().lastChapterRead)
            assertEquals(listOf(4.0), fakeTracker.syncedAnimeEpisodes)
            assertEquals(listOf(7.0), fakeTracker.syncedMangaChapters)
        } finally {
            scope.cancel()
            db.close()
            extras.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun diTrackInteractorsAndAppStateFlow9WiringRoundTripCleanly() = runBlocking {
        val tempRoot = Files.createTempDirectory("animetail-flow9-appstate").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val db = AndroidSqlDelightStore(dbDir)
        val extras = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val paths = AppPaths(tempRoot)
        InjektBootstrap.init(paths)
        val settingsStore = SettingsStore(paths.settingsFile)
        val appState = DesktopAppState(paths, settingsStore, db, extras)
        try {
            assertEquals(16, appState.androidTrackerManager.trackers.size)
            assertSame(appState.trackerManager, appState.appGraph.resolve<UnifiedTrackerManager>())
            assertSame(appState.connectionsManager.discord, appState.discordConnection)
            assertNotNull(appState.trackerDependencies)
            assertNotNull(appState.trackPreferences)
            assertNotNull(appState.connectionsPreferences)
            assertNotNull(appState.trackEpisode)
            assertNotNull(appState.trackChapter)
            assertNotNull(appState.refreshAnimeTracks)
            assertNotNull(appState.refreshMangaTracks)
            assertNotNull(appState.delayedAnimeTrackingStore)
            assertNotNull(appState.delayedMangaTrackingStore)
            assertNotNull(appState.delayedAnimeTrackingUpdateJob)
            assertNotNull(appState.delayedMangaTrackingUpdateJob)

            val animeId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/anime/sync-ep",
                    title = "Sync Anime",
                    favorite = true,
                ),
            )
            db.upsertEpisodesByAnimeId(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/ep/1", name = "Ep 1", episodeNumber = 1.0, seen = false),
                    EpisodeItem(animeId = animeId, url = "/ep/2", name = "Ep 2", episodeNumber = 2.0, seen = false),
                    EpisodeItem(animeId = animeId, url = "/ep/3", name = "Ep 3", episodeNumber = 3.0, seen = false),
                ),
            )
            val mangaId = db.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 2L,
                    url = "/manga/sync-ch",
                    title = "Sync Manga",
                    favorite = true,
                ),
            )
            db.upsertChaptersByMangaId(
                mangaId,
                listOf(
                    ChapterItem(mangaId = mangaId, url = "/ch/1", name = "Ch 1", chapterNumber = 1.0, read = false),
                    ChapterItem(mangaId = mangaId, url = "/ch/2", name = "Ch 2", chapterNumber = 2.0, read = false),
                ),
            )

            val addAnime: AddAnimeTracks = appState.addAnimeTracks
            val addManga: AddMangaTracks = appState.addMangaTracks
            val refreshAnime: RefreshAnimeTracks = appState.refreshAnimeTracks
            val refreshManga: RefreshMangaTracks = appState.refreshMangaTracks
            val syncEp: SyncEpisodeProgressWithTrack = appState.syncEpisodeProgressWithTrack
            val syncCh: SyncChapterProgressWithTrack = appState.syncChapterProgressWithTrack

            val animeTrack = AnimeTrack(
                id = 0L,
                animeId = animeId,
                trackerId = TrackerManager.ANILIST,
                remoteId = 55L,
                libraryId = null,
                title = "Sync Anime",
                lastEpisodeSeen = 2.0,
                totalEpisodes = 12L,
                status = 1L,
                score = 0.0,
                remoteUrl = "",
                startDate = 0L,
                finishDate = 0L,
                private = false,
            )
            val mangaTrack = MangaTrack(
                id = 0L,
                mangaId = mangaId,
                trackerId = TrackerManager.MY_ANIME_LIST,
                remoteId = 77L,
                libraryId = null,
                title = "Sync Manga",
                lastChapterRead = 1.0,
                totalChapters = 24L,
                status = 1L,
                score = 0.0,
                remoteUrl = "",
                startDate = 0L,
                finishDate = 0L,
                private = false,
            )
            addAnime.bind(animeTrack)
            addManga.bind(mangaTrack)

            // Unlogged trackers skip cleanly with zero errors
            assertTrue(refreshAnime.await(animeId).isEmpty())
            assertTrue(refreshManga.await(mangaId).isEmpty())

            syncEp.await(animeId, animeTrack)
            syncCh.await(mangaId, mangaTrack)

            val eps = db.getEpisodeItems(animeId).sortedBy { it.episodeNumber }
            assertEquals(listOf(true, true, false), eps.map { it.seen })
            val chs = db.getChapterItems(mangaId).sortedBy { it.chapterNumber }
            assertEquals(listOf(true, false), chs.map { it.read })

            // Verify eu.kanade.presentation.track.* models map cleanly from TrackItem
            val desktopTrack = TrackItem(
                mediaType = MediaType.ANIME,
                entryId = animeId,
                trackerId = TrackerManager.ANILIST,
                remoteId = 55L,
                title = "Sync Anime",
                progress = 2.0,
                totalCount = 12L,
                status = 1L,
                score = 8.0,
            )
            val animeUi = AnimeTrackUiEntry(
                trackerId = desktopTrack.trackerId,
                trackerName = "AniList",
                logoColor = Color(TrackerManager.logoColorFor(desktopTrack.trackerId)),
                track = desktopTrack,
                statusLabel = "Watching",
                scoreDisplay = "8/10",
            )
            val mangaUi = MangaTrackUiEntry(
                trackerId = TrackerManager.MY_ANIME_LIST,
                trackerName = "MyAnimeList",
                logoColor = Color(TrackerManager.logoColorFor(TrackerManager.MY_ANIME_LIST)),
                track = desktopTrack.copy(mediaType = MediaType.MANGA, trackerId = TrackerManager.MY_ANIME_LIST),
                statusLabel = "Reading",
                scoreDisplay = "8/10",
            )
            val animeSearch = AnimeTrackSearchItem(remoteId = 55L, title = "Sync Anime", totalEpisodes = 12L)
            val mangaSearch = MangaTrackSearchItem(remoteId = 77L, title = "Sync Manga", totalChapters = 24L)
            assertEquals("Sync Anime", animeUi.track?.title)
            assertEquals("MyAnimeList", mangaUi.trackerName)
            assertEquals(12L, animeSearch.totalEpisodes)
            assertEquals(24L, mangaSearch.totalChapters)
        } finally {
            appState.shutdown()
            tempRoot.deleteRecursively()
        }
    }

    private class FakeToggleableTracker(
        id: Long,
        name: String,
        deps: TrackerDependencies,
    ) : BaseTracker(id, name, deps), AnimeTracker, MangaTracker {
        var failUpdates: Boolean = false
        val syncedAnimeEpisodes = mutableListOf<Double>()
        val syncedMangaChapters = mutableListOf<Double>()

        override val isLoggedIn: Boolean = true
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true
        override fun username(): String = "fake-user"
        override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(1L to "Active", 2L to "Done")
        override suspend fun search(
            mediaType: MediaType,
            query: String,
        ): List<com.animetail.desktop.track.TrackerSearchResult> = emptyList()
        override suspend fun syncProgress(
            mediaType: MediaType,
            remoteId: Long,
            progress: Int,
            status: Long,
            score: Double,
        ): Boolean = !failUpdates
        override fun getLogo(): Int = 0
        override fun getLogoColor(): Int = 0
        override fun getCompletionStatus(): Long = 2L
        override fun getScoreList(): List<String> = listOf("-")
        override suspend fun login(username: String, password: String) = Unit
        override suspend fun refreshUser() = Unit
        override fun getStatusListAnime(): List<Long> = listOf(1L, 2L)
        override fun getStatusForAnime(status: Long): String = status.toString()
        override fun getWatchingStatus(): Long = 1L
        override fun getRewatchingStatus(): Long = 3L
        override fun displayScore(track: AnimeTrack): String = "-"
        override fun getStatusListManga(): List<Long> = listOf(1L, 2L)
        override fun getStatusForManga(status: Long): String = status.toString()
        override fun getReadingStatus(): Long = 1L
        override fun getRereadingStatus(): Long = 3L
        override fun displayScore(track: MangaTrack): String = "-"

        override suspend fun add(track: AnimeTrack): AnimeTrack = update(track)
        override suspend fun update(track: AnimeTrack, didWatchEpisode: Boolean): AnimeTrack {
            if (failUpdates) error("offline")
            syncedAnimeEpisodes.add(track.lastEpisodeSeen)
            return track
        }
        override suspend fun bind(track: AnimeTrack, hasSeenEpisodes: Boolean): AnimeTrack = track
        override suspend fun searchAnime(query: String): List<AnimeTrackSearch> = emptyList()
        override suspend fun refresh(track: AnimeTrack): AnimeTrack = track

        override suspend fun add(track: MangaTrack): MangaTrack = update(track)
        override suspend fun update(track: MangaTrack, didReadChapter: Boolean): MangaTrack {
            if (failUpdates) error("offline")
            syncedMangaChapters.add(track.lastChapterRead)
            return track
        }
        override suspend fun bind(track: MangaTrack, hasReadChapters: Boolean): MangaTrack = track
        override suspend fun search(query: String): List<MangaTrackSearch> = emptyList()
        override suspend fun refresh(track: MangaTrack): MangaTrack = track
    }
}
