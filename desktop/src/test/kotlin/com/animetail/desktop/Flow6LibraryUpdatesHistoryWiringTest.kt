package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.library.anime.AnimeMetadataUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.library.manga.MangaMetadataUpdateJob
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenModel
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenState
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenModel
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySettingsViewModel
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryViewModel
import eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySettingsViewModel
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryViewModel
import eu.kanade.tachiyomi.ui.libraryupdateerror.LibraryUpdateErrorsViewModel
import eu.kanade.tachiyomi.ui.updates.UpdatesSettingsViewModel
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesViewModel
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import mihon.core.migration.Migration
import mihon.core.migration.Migrator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.PreferenceStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow6LibraryUpdatesHistoryWiringTest {

    @Test
    fun appGraphRunsAll50MigrationsAndResolvesFlow6Services() {
        val tempRoot = Files.createTempDirectory("animetail-flow6-test").toFile()
        val sqlDelight = AndroidSqlDelightStore(tempRoot)
        val extrasStore = DesktopExtrasStore(File(tempRoot, "desktop_extras.db"))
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
            )

            runBlocking {
                Migrator.awaitAndRelease()
            }

            val migrations = AppGraph.resolve<List<Migration>>()
            assertEquals(50, migrations.size, "Expected all 50 migrations (15 appPureJvm + 35 desktop)")

            val prefStore = AppGraph.resolve<PreferenceStore>()
            assertEquals(150, prefStore.getInt("last_version_code", 0).get())

            // Library update jobs & notifiers
            assertNotNull(AppGraph.resolve<AnimeLibraryUpdateNotifier>())
            assertNotNull(AppGraph.resolve<AnimeLibraryUpdateJob>())
            assertNotNull(AppGraph.resolve<AnimeMetadataUpdateJob>())
            assertNotNull(AppGraph.resolve<MangaLibraryUpdateNotifier>())
            assertNotNull(AppGraph.resolve<MangaLibraryUpdateJob>())
            assertNotNull(AppGraph.resolve<MangaMetadataUpdateJob>())

            // ViewModels registered in MihonViewModelFactory
            val factory = AppGraph.resolve<MihonViewModelFactory>()
            val animeLibVm = factory.create<AnimeLibraryViewModel>()
            assertNotNull(factory.create<AnimeLibrarySettingsViewModel>())
            assertNotNull(factory.create<MangaLibraryViewModel>())
            assertNotNull(factory.create<MangaLibrarySettingsViewModel>())
            assertNotNull(factory.create<AnimeUpdatesViewModel>())
            assertNotNull(factory.create<MangaUpdatesViewModel>())
            assertNotNull(factory.create<UpdatesSettingsViewModel>())
            assertNotNull(factory.create<AnimeHistoryViewModel>())
            assertNotNull(factory.create<MangaHistoryViewModel>())
            val animeCatVm = factory.create<AnimeCategoryScreenModel>()
            assertNotNull(factory.create<MangaCategoryScreenModel>())
            assertNotNull(factory.create<HomeFeedScreenModel>())
            assertNotNull(factory.create<LibraryUpdateErrorsViewModel>())

            // Exercise category + library VMs against the real temp database
            animeCatVm.createCategory("Favorites")
            val catState = animeCatVm.state.value as AnimeCategoryScreenState.Success
            assertTrue(catState.categories.any { it.name == "Favorites" })

            val animeId = sqlDelight.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/anime/flow6-test",
                    title = "Flow 6 Sample Anime",
                    favorite = true,
                ),
            )
            assertTrue(animeId > 0L)
            animeLibVm.refresh()
            assertEquals(1, animeLibVm.state.value.entries.size)
            animeLibVm.toggleSelection(animeId)
            assertTrue(animeId in animeLibVm.state.value.selection)
            animeLibVm.clearSelection()
            assertTrue(animeLibVm.state.value.selection.isEmpty())

            // Verify DesktopAppState factory wrappers work cleanly
            val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)
            try {
                assertNotNull(appState.animeLibraryUpdateJob)
                assertNotNull(appState.mangaLibraryUpdateJob)
                assertNotNull(appState.createMigrateAnimeViewModel())
                assertNotNull(appState.createMigrateMangaViewModel())
                assertNotNull(appState.createUpcomingAnimeViewModel())
                assertNotNull(appState.createUpcomingMangaViewModel())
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
