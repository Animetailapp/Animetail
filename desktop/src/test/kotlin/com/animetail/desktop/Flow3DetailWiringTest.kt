package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController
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

class Flow3DetailWiringTest {

    @Test
    fun animeAndMangaDetailViewModelsAndCastControllerWorkEndToEnd() {
        val tempRoot = Files.createTempDirectory("animetail-flow3-test").toFile()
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

            // Resolve AnimeCastController via AppGraph
            val castController = AppGraph.resolve<AnimeCastController>()
            assertNotNull(castController)
            assertNotNull(CastSendState())

            val animeId = sqlDelight.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/anime/frieren",
                    title = "Frieren",
                ),
            )
            sqlDelight.upsertEpisodesByAnimeId(
                animeId,
                listOf(
                    EpisodeItem(animeId = animeId, url = "/ep/1", name = "Ep 1", episodeNumber = 1.0),
                ),
            )
            val mangaId = sqlDelight.upsertEntry(
                MediaEntry(
                    mediaType = MediaType.MANGA,
                    sourceId = 2L,
                    url = "/manga/berserk",
                    title = "Berserk",
                ),
            )
            sqlDelight.upsertChaptersByMangaId(
                mangaId,
                listOf(
                    ChapterItem(mangaId = mangaId, url = "/ch/1", name = "Ch 1", chapterNumber = 1.0),
                ),
            )

            val animeEntry = sqlDelight.getEntryById(animeId, MediaType.ANIME, extrasStore)!!
            val mangaEntry = sqlDelight.getEntryById(mangaId, MediaType.MANGA, extrasStore)!!

            val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)
            try {
                assertNotNull(appState.animeCastController)

                // AnimeViewModel
                val animeVm = appState.createAnimeViewModel(animeEntry)
                animeVm.loadEpisodes()
                assertEquals(1, animeVm.state.value.episodes.size)
                assertFalse(animeVm.state.value.entry.favorite)
                animeVm.toggleFavorite()
                assertTrue(animeVm.state.value.entry.favorite)
                val epId = animeVm.state.value.episodes.first().id
                animeVm.markEpisodeSeen(epId, true)
                assertTrue(animeVm.state.value.episodes.first().seen)

                // MangaViewModel
                val mangaVm = appState.createMangaViewModel(mangaEntry)
                mangaVm.loadChapters()
                assertEquals(1, mangaVm.state.value.chapters.size)
                assertFalse(mangaVm.state.value.entry.favorite)
                mangaVm.toggleFavorite()
                assertTrue(mangaVm.state.value.entry.favorite)
                val chId = mangaVm.state.value.chapters.first().id
                mangaVm.markChapterRead(chId, true)
                assertTrue(mangaVm.state.value.chapters.first().read)

                // Cover/Image screen models
                val animeImageVm = appState.createAnimeImageScreenModel(animeEntry)
                animeImageVm.setCustomCover("file:///custom_anime.png")
                assertTrue(animeImageVm.state.value.isCustomCover)
                animeImageVm.resetCustomCover()
                assertFalse(animeImageVm.state.value.isCustomCover)

                val mangaCoverVm = appState.createMangaCoverViewModel(mangaEntry)
                mangaCoverVm.setCustomCover("file:///custom_manga.png")
                assertTrue(mangaCoverVm.state.value.isCustomCover)
                mangaCoverVm.resetCustomCover()
                assertFalse(mangaCoverVm.state.value.isCustomCover)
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
