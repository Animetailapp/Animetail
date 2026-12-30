package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionLanguages
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionSources
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionsByType
import eu.kanade.domain.extension.anime.interactor.TrustAnimeExtension
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionLanguages
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionSources
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionsByType
import eu.kanade.domain.extension.manga.interactor.TrustMangaExtension
import eu.kanade.domain.source.anime.interactor.GetEnabledAnimeSources
import eu.kanade.domain.source.manga.interactor.GetEnabledMangaSources
import eu.kanade.tachiyomi.extension.ExtensionUpdateNotifier
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.anime.installer.InstallerAnime
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionInstallService
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionInstaller
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionLoader
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.extension.manga.installer.InstallerManga
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionInstallService
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionInstaller
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionLoader
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionFilterViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeExtensionDetailsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesFilterViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.feed.SourceFeedScreenModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionFilterViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaExtensionDetailsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.migration.search.MigrateMangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesFilterViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.browse.BrowseMangaSourceViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchViewModel
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.nio.file.Files

class Flow2BrowseExtensionWiringTest {

    @Test
    fun appGraphResolvesExtensionManagersInteractorsAndBrowseViewModels() {
        val tempRoot = Files.createTempDirectory("animetail-flow2-test").toFile()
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
            val networkHelper = Injekt.get<NetworkHelper>()
            val json = Injekt.get<Json>()

            AppGraph.reinitializeForTest(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                settingsStore = settingsStore,
                extensionManager = extManager,
                networkHelper = networkHelper,
                json = json,
            )

            // Managers, loaders, installers, notifier
            val animeExtManager = AppGraph.resolve<AnimeExtensionManager>()
            val mangaExtManager = AppGraph.resolve<MangaExtensionManager>()
            val notifier = AppGraph.resolve<ExtensionUpdateNotifier>()
            assertNotNull(AppGraph.resolve<AnimeExtensionLoader>())
            assertNotNull(AppGraph.resolve<MangaExtensionLoader>())
            assertNotNull(AppGraph.resolve<AnimeExtensionInstaller>())
            assertNotNull(AppGraph.resolve<MangaExtensionInstaller>())
            assertNotNull(AppGraph.resolve<InstallerAnime>())
            assertNotNull(AppGraph.resolve<InstallerManga>())
            assertNotNull(AppGraph.resolve<AnimeExtensionInstallService>())
            assertNotNull(AppGraph.resolve<MangaExtensionInstallService>())

            // All 8 eu.kanade.domain.extension.* interactors + source interactors
            assertNotNull(AppGraph.resolve<GetAnimeExtensionsByType>())
            assertNotNull(AppGraph.resolve<GetAnimeExtensionLanguages>())
            assertNotNull(AppGraph.resolve<GetAnimeExtensionSources>())
            assertNotNull(AppGraph.resolve<TrustAnimeExtension>())
            assertNotNull(AppGraph.resolve<GetMangaExtensionsByType>())
            assertNotNull(AppGraph.resolve<GetMangaExtensionLanguages>())
            assertNotNull(AppGraph.resolve<GetMangaExtensionSources>())
            assertNotNull(AppGraph.resolve<TrustMangaExtension>())
            assertNotNull(AppGraph.resolve<GetEnabledAnimeSources>())
            assertNotNull(AppGraph.resolve<GetEnabledMangaSources>())

            // ExtensionUpdateNotifier behavior
            val pending = notifier.hasPendingUpdates(
                installedVersionByPkg = mapOf("pkg.a" to 1L, "pkg.b" to 3L),
                availableVersionByPkg = mapOf("pkg.a" to 2L, "pkg.b" to 3L),
            )
            assertEquals(listOf("pkg.a"), pending)
            assertTrue(notifier.formatUpdateSummary(pending).contains("pkg.a"))

            // ViewModelFactory resolves all registered Browse ViewModels
            val factory = AppGraph.resolve<MihonViewModelFactory>()
            val animeSourcesVm = factory.create<AnimeSourcesViewModel>()
            val mangaSourcesVm = factory.create<MangaSourcesViewModel>()
            val animeSourcesFilterVm = factory.create<AnimeSourcesFilterViewModel>()
            val mangaSourcesFilterVm = factory.create<MangaSourcesFilterViewModel>()
            assertNotNull(factory.create<AnimeExtensionsViewModel>())
            assertNotNull(factory.create<MangaExtensionsViewModel>())
            assertNotNull(factory.create<AnimeExtensionFilterViewModel>())
            assertNotNull(factory.create<MangaExtensionFilterViewModel>())
            assertNotNull(factory.create<GlobalAnimeSearchViewModel>())
            assertNotNull(factory.create<GlobalMangaSearchViewModel>())
            assertNotNull(factory.create<AnimeSearchViewModel>())
            assertNotNull(factory.create<MangaSearchViewModel>())
            assertNotNull(factory.create<MigrateAnimeSearchViewModel>())
            assertNotNull(factory.create<MigrateMangaSearchViewModel>())

            // Toggle source filters & pins against the active AppGraph singletons
            val activeSettings = AppGraph.resolve<SettingsStore>()
            val activeExtManager = AppGraph.resolve<ExtensionManager>()
            val prevPinned = activeSettings.current.pinnedSourceKeys
            val prevDisabled = activeSettings.current.disabledSourceKeys
            try {
                assertTrue(animeSourcesFilterVm.isEnabled(101L))
                animeSourcesFilterVm.toggle(101L)
                assertFalse(animeSourcesFilterVm.isEnabled(101L))
                assertTrue(mangaSourcesFilterVm.isEnabled(202L))
                mangaSourcesFilterVm.toggle(202L)
                assertFalse(mangaSourcesFilterVm.isEnabled(202L))
                animeSourcesVm.togglePin(101L)
                mangaSourcesVm.togglePin(202L)
                assertTrue("ANIME_101" in activeSettings.current.pinnedSourceKeys)
                assertTrue("MANGA_202" in activeSettings.current.pinnedSourceKeys)

                // Trust/untrust via Android extension managers
                animeExtManager.trust("pkg.anime.test")
                mangaExtManager.trust("pkg.manga.test")
                assertTrue(activeExtManager.isExtensionTrusted("pkg.anime.test"))
                assertTrue(activeExtManager.isExtensionTrusted("pkg.manga.test"))

                // Direct ViewModels requiring runtime descriptor / extension / appState
                val animeSourceDesc = DesktopSourceDescriptor(1L, "Test Anime", "en", MediaType.ANIME)
                val mangaSourceDesc = DesktopSourceDescriptor(2L, "Test Manga", "es", MediaType.MANGA)
                assertNotNull(BrowseAnimeSourceViewModel(activeExtManager, animeSourceDesc))
                assertNotNull(BrowseMangaSourceViewModel(activeExtManager, mangaSourceDesc))
                val dummyAnimeExt =
                    LoadedApkExtension(
                        "pkg.anime.test",
                        "A",
                        "1.0",
                        1L,
                        MediaType.ANIME,
                        false,
                        File(tempRoot, "a.apk"),
                    )
                val dummyMangaExt =
                    LoadedApkExtension(
                        "pkg.manga.test",
                        "M",
                        "1.0",
                        1L,
                        MediaType.MANGA,
                        false,
                        File(tempRoot, "m.apk"),
                    )
                assertTrue(AnimeExtensionDetailsViewModel(activeExtManager, dummyAnimeExt).isTrusted())
                assertTrue(MangaExtensionDetailsViewModel(activeExtManager, dummyMangaExt).isTrusted())
            } finally {
                animeExtManager.untrust("pkg.anime.test")
                mangaExtManager.untrust("pkg.manga.test")
                activeSettings.update { it.copy(pinnedSourceKeys = prevPinned, disabledSourceKeys = prevDisabled) }
            }

            val animeSourceDesc = DesktopSourceDescriptor(1L, "Test Anime", "en", MediaType.ANIME)

            // FeedScreenModel + SourceFeedScreenModel + DesktopAppState wiring
            val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)
            try {
                assertNotNull(appState.animeExtensionManager)
                assertNotNull(appState.mangaExtensionManager)
                assertNotNull(appState.extensionUpdateNotifier)
                assertNotNull(appState.viewModelFactory)
                assertNotNull(appState.getAnimeExtensionsByType)
                assertNotNull(appState.getMangaExtensionsByType)
                assertNotNull(appState.getAnimeExtensionLanguages)
                assertNotNull(appState.getMangaExtensionLanguages)
                assertNotNull(appState.trustAnimeExtension)
                assertNotNull(appState.trustMangaExtension)
                assertNotNull(appState.getEnabledAnimeSources)
                assertNotNull(appState.getEnabledMangaSources)

                val feedVm = FeedScreenModel(appState)
                extrasStore.upsertFeedItem(
                    FeedSavedSearchItem(mediaType = MediaType.ANIME, sourceId = 1L, name = "Top", query = ""),
                )
                feedVm.load()
                assertEquals(1, feedVm.state.value.items.size)
                assertEquals(1, SourceFeedScreenModel(appState, animeSourceDesc).getSavedFeeds().size)
                feedVm.delete(feedVm.state.value.items.first().id)
                assertEquals(0, feedVm.state.value.items.size)
            } finally {
                appState.shutdown()
            }
        } finally {
            sqlDelight.close()
            extrasStore.close()
            tempRoot.deleteRecursively()
        }
    }
}
