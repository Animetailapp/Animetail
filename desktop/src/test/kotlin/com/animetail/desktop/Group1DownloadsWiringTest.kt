package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.presentation.download.library.catalog.DownloadSortMode
import eu.kanade.presentation.download.library.components.DownloadedItemTexts
import eu.kanade.presentation.download.library.title.DownloadedFile
import eu.kanade.presentation.download.library.title.DownloadedItem
import eu.kanade.presentation.download.library.title.DownloadedItemFilter
import eu.kanade.presentation.download.library.title.DownloadedItemOrder
import eu.kanade.presentation.download.library.title.filterAndSortDownloadedItems
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadConditions
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadJob
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadPriority
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadStore
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloader
import eu.kanade.tachiyomi.data.download.anime.DownloadStreamRelay
import eu.kanade.tachiyomi.data.download.anime.ffmpegFailureFromExitCode
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadJob
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Group1DownloadsWiringTest {

    @Test
    fun appGraphResolvesGroup1DownloadJobsAndConditions() {
        val tempRoot = Files.createTempDirectory("animetail-g1-di").toFile()
        val dbDir = File(tempRoot, "sql").apply { mkdirs() }
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val paths = AppPaths(tempRoot)
            InjektBootstrap.init(paths)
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
                scope = scope,
            )
            assertNotNull(AppGraph.resolve<AnimeDownloadJob>())
            assertNotNull(AppGraph.resolve<MangaDownloadJob>())
        } finally {
            scope.cancel()
            sqlDelight.close()
            extrasStore.close()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun presentationDownloadHelpersFilterSortAndFormatSubtitle() {
        assertEquals(4, DownloadSortMode.entries.size)
        val subtitle = DownloadedItemTexts.subtitle("MySource", 2048L, 3)
        assertTrue(subtitle.contains("MySource"))
        assertTrue(subtitle.contains("3"))
        assertTrue(subtitle.contains("KB"))

        val items = listOf(
            DownloadedItem(
                id = 1L,
                name = "Ep 2",
                number = 2.0,
                file = DownloadedFile("/tmp/2.mp4", "2.mp4", bytes = 500L, modifiedAt = 100L),
                started = true,
                finished = false,
                bookmarked = true,
            ),
            DownloadedItem(
                id = 2L,
                name = "Ep 1",
                number = 1.0,
                file = DownloadedFile("/tmp/1.mp4", "1.mp4", bytes = 2000L, modifiedAt = 300L),
                started = true,
                finished = true,
                bookmarked = false,
            ),
            DownloadedItem(
                id = 3L,
                name = "Ep 3",
                number = 3.0,
                file = DownloadedFile("/tmp/3.mp4", "3.mp4", bytes = 1000L, modifiedAt = 200L),
                started = false,
                finished = false,
                bookmarked = false,
            ),
        )

        assertEquals(3, filterAndSortDownloadedItems(items, DownloadedItemFilter.All, DownloadedItemOrder.Source).size)
        assertEquals(
            listOf(1L, 3L),
            filterAndSortDownloadedItems(
                items,
                DownloadedItemFilter.Unfinished,
                DownloadedItemOrder.NumberAscending,
            ).map {
                it.id
            },
        )
        assertEquals(
            listOf(1L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.Started, DownloadedItemOrder.Source).map { it.id },
        )
        assertEquals(
            listOf(2L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.Finished, DownloadedItemOrder.Source).map {
                it.id
            },
        )
        assertEquals(
            listOf(1L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.Bookmarked, DownloadedItemOrder.Source).map {
                it.id
            },
        )
        assertEquals(
            listOf(2L, 3L, 1L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.All, DownloadedItemOrder.Size).map { it.id },
        )
        assertEquals(
            listOf(2L, 3L, 1L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.All, DownloadedItemOrder.Modified).map { it.id },
        )
        assertEquals(
            listOf(3L, 1L, 2L),
            filterAndSortDownloadedItems(items, DownloadedItemFilter.All, DownloadedItemOrder.NumberDescending).map {
                it.id
            },
        )
    }

    @Test
    fun group1BDownloadCachePriorityConditionsAndFailureHelpersWork() {
        val tempRoot = Files.createTempDirectory("animetail-g1b").toFile()
        try {
            val provider = AnimeDownloadProvider(tempRoot)
            val cache = AnimeDownloadCache(provider)
            val store = AnimeDownloadStore(File(tempRoot, "anime_queue.json"))
            val sourceDir = File(tempRoot, "downloads/MySrc").apply { mkdirs() }
            assertTrue(sourceDir.exists())

            val resolved = cache.resolveSourceDirectories(mapOf("mysrc" to listOf(10L, 20L)))
            assertEquals(setOf(10L, 20L), resolved.keys)
            assertTrue(resolved[10L] === resolved[20L])

            // ffmpegFailureFromExitCode wraps FFmpegExitCodes cleanly
            val failure = ffmpegFailureFromExitCode(1)
            assertNotNull(failure.message)
            assertTrue(failure.message!!.isNotBlank())

            // DownloadStreamRelay HLS input options
            assertTrue(
                DownloadStreamRelay("https://example.com/playlist.m3u8").hlsInputOptions(isHls = true).isNotBlank(),
            )

            // AnimeDownloader conditions hold & prioritized enqueue
            val offlineDownloader = AnimeDownloader(
                provider = provider,
                cache = cache,
                store = store,
                conditionsProvider = {
                    AnimeDownloadConditions(
                        onlyOnWifi = true,
                        autoDownloadRestrictions = emptySet(),
                    )
                },
                deviceStateProvider = {
                    AnimeDownloadConditions.DeviceState(
                        isOnline = false,
                        isWifi = false,
                        isUnmetered = false,
                        isCharging = false,
                    )
                },
            )
            val holds = offlineDownloader.currentHolds()
            assertEquals(AnimeDownloadConditions.Hold.NO_NETWORK, holds.manual)
            assertEquals(AnimeDownloadConditions.Hold.NO_NETWORK, holds.automatic)

            val dBacklog = AnimeDownload(
                sourceId = 10L,
                sourceName = "MySrc",
                animeId = 2L,
                animeTitle = "Backlog",
                episodeId = 201L,
                episodeName = "Ep 1",
                automatic = true,
            )
            val dUpNext = AnimeDownload(
                sourceId = 10L,
                sourceName = "MySrc",
                animeId = 1L,
                animeTitle = "Watching",
                episodeId = 102L,
                episodeName = "Ep 2",
                automatic = true,
            )
            val now = System.currentTimeMillis()
            val priority = AnimeDownloadPriority(
                activity = mapOf(
                    1L to AnimeDownloadPriority.WatchActivity(lastWatchedAt = now - 1000L, upNextEpisodeId = 102L),
                ),
                now = now,
            )
            offlineDownloader.enqueuePrioritized(listOf(dBacklog), priority)
            offlineDownloader.enqueuePrioritized(listOf(dUpNext), priority)
            assertEquals(2, offlineDownloader.queue.value.size)
            assertEquals(102L, offlineDownloader.queue.value.first().episodeId)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
