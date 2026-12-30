package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssueLog
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadNotifier
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadPendingDeleter
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadStore
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloader
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadNotifier
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadPendingDeleter
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadProvider
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadStore
import eu.kanade.tachiyomi.data.download.manga.MangaDownloader
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow7DownloadsWiringTest {

    @Test
    fun appGraphResolvesDownloadManagersSubComponentsAndViewModels() {
        val tempRoot = Files.createTempDirectory("animetail-flow7-test").toFile()
        val paths = AppPaths(tempRoot)
        InjektBootstrap.init(paths)
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        try {
            val settingsStore = SettingsStore(paths.settingsFile)
            val extManager = ExtensionManager(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                localAnimeDirProvider = { paths.localAnimeDir },
                localMangaDirProvider = { paths.localMangaDir },
            )
            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                settingsStore = settingsStore,
                extensionManager = extManager,
                networkHelper = Injekt.get<NetworkHelper>(),
                json = Injekt.get<Json>(),
            )

            // Anime download stack
            val animeMgr = AppGraph.resolve<AnimeDownloadManager>()
            assertNotNull(AppGraph.resolve<AnimeDownloadProvider>())
            assertNotNull(AppGraph.resolve<AnimeDownloadCache>())
            assertNotNull(AppGraph.resolve<AnimeDownloadStore>())
            assertNotNull(AppGraph.resolve<AnimeDownloadPendingDeleter>())
            val issueLog = AppGraph.resolve<AnimeDownloadIssueLog>()
            assertNotNull(AppGraph.resolve<AnimeDownloadNotifier>())
            assertNotNull(AppGraph.resolve<AnimeDownloader>())

            // Manga download stack
            val mangaMgr = AppGraph.resolve<MangaDownloadManager>()
            assertNotNull(AppGraph.resolve<MangaDownloadProvider>())
            assertNotNull(AppGraph.resolve<MangaDownloadCache>())
            assertNotNull(AppGraph.resolve<MangaDownloadStore>())
            assertNotNull(AppGraph.resolve<MangaDownloadPendingDeleter>())
            assertNotNull(AppGraph.resolve<MangaDownloadNotifier>())
            assertNotNull(AppGraph.resolve<MangaDownloader>())

            // ViewModels
            val factory = AppGraph.resolve<MihonViewModelFactory>()
            val animeVm = factory.create<AnimeDownloadQueueViewModel>()
            val mangaVm = factory.create<MangaDownloadQueueViewModel>()
            assertTrue(animeVm.queue.value.isEmpty())
            assertTrue(mangaVm.queue.value.isEmpty())
            assertFalse(animeVm.isRunning.value)
            assertFalse(mangaVm.isRunning.value)

            // Issue log round-trip
            issueLog.add(
                animeId = 10L,
                animeTitle = "Show",
                episodeName = "Ep 1",
                sourceName = "TestSrc",
                error = "HTTP 500",
                failedVideos = listOf("v1"),
                outcome = eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssue.Outcome.FAILED,
            )
            assertEquals(1, issueLog.issues.value.size)
            issueLog.clear()
            assertTrue(issueLog.issues.value.isEmpty())

            // Cache & provider smoke checks
            assertFalse(animeMgr.isEpisodeDownloaded("Src", "Show", "Ep 1"))
            assertFalse(mangaMgr.isChapterDownloaded("Src", "Manga", "Ch 1"))
            assertEquals(0, animeMgr.getDownloadCount("Src", "Show"))
            assertEquals(0, mangaMgr.getDownloadCount("Src", "Manga"))
            assertEquals(0, animeMgr.deletePendingEpisodes())
            assertEquals(0, mangaMgr.deletePendingChapters())

            // Queue model construction sanity
            val aDl =
                AnimeDownload(
                    sourceId = 1L,
                    sourceName = "S",
                    animeId = 10L,
                    animeTitle = "A",
                    episodeId = 100L,
                    episodeName = "E1",
                )
            val mDl =
                MangaDownload(
                    sourceId = 2L,
                    sourceName = "S",
                    mangaId = 20L,
                    mangaTitle = "M",
                    chapterId = 200L,
                    chapterName = "C1",
                )
            assertEquals(100L, aDl.episodeId)
            assertEquals(200L, mDl.chapterId)

            // DesktopAppState wrappers
            val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)
            try {
                assertNotNull(appState.animeDownloadManager)
                assertNotNull(appState.mangaDownloadManager)
                assertNotNull(appState.createAnimeDownloadQueueViewModel())
                assertNotNull(appState.createMangaDownloadQueueViewModel())
                assertNotNull(appState.createDownloadedTitlesViewModel())
            } finally {
                appState.shutdown()
            }
        } finally {
            runCatching { sqlDelight.close() }
            runCatching { extrasStore.close() }
            runCatching { tempRoot.deleteRecursively() }
        }
    }
}
