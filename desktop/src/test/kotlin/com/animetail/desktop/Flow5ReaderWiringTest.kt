package com.animetail.desktop

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.core.TappingInvertMode
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.reader.SaveImageNotifier
import eu.kanade.tachiyomi.ui.reader.loader.ChapterLoader
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.setting.GeneralSettings
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.ui.reader.setting.WebtoonDetection
import eu.kanade.tachiyomi.ui.reader.viewer.PagedSettings
import eu.kanade.tachiyomi.ui.reader.viewer.TapAction
import eu.kanade.tachiyomi.ui.reader.viewer.TapZoneMode
import eu.kanade.tachiyomi.ui.reader.viewer.ViewerConfig
import eu.kanade.tachiyomi.ui.reader.viewer.ViewerSettings
import eu.kanade.tachiyomi.ui.reader.viewer.applyTappingInvert
import eu.kanade.tachiyomi.ui.reader.viewer.buildReaderColorFilter
import eu.kanade.tachiyomi.ui.reader.viewer.calculateChapterGap
import eu.kanade.tachiyomi.ui.reader.viewer.computeDoublePagePair
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewerAdapter
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerViewers
import eu.kanade.tachiyomi.ui.reader.viewer.resolveTapAction
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.SimpleLongStripSettings
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.WebtoonViewer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO

class Flow5ReaderWiringTest {

    private fun tinyPngBytes(): ByteArray {
        val img = BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB)
        val out = ByteArrayOutputStream()
        ImageIO.write(img, "png", out)
        return out.toByteArray()
    }

    @Test
    fun readerServicesViewModelsLoadersNavigationAndViewersWorkEndToEnd() {
        val tempRoot = Files.createTempDirectory("animetail-flow5-test").toFile()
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

            // DI resolution
            assertNotNull(AppGraph.resolve<ReaderPreferences>())
            val notifier = AppGraph.resolve<SaveImageNotifier>()
            val loader = AppGraph.resolve<ChapterLoader>()
            val factory = AppGraph.resolve<MihonViewModelFactory>()
            val settingsVm = factory.create<ReaderSettingsViewModel>()
            assertTrue(notifier.formatSavedMessage(File(tempRoot, "p1.png")).contains("p1.png"))

            // Settings ViewModel overrides + enums + heuristics
            settingsVm.setPerMangaReaderMode(99L, ReaderMode.DOUBLE_PAGE)
            settingsVm.setPerMangaScaleType(99L, ReaderScaleType.FIT_WIDTH)
            assertEquals(ReaderMode.DOUBLE_PAGE, settingsStore.current.perMangaReaderMode[99L])
            assertEquals(ReaderScaleType.FIT_WIDTH, settingsStore.current.perMangaScaleType[99L])
            settingsVm.resetPerMangaOverrides(99L)
            assertFalse(settingsStore.current.perMangaReaderMode.containsKey(99L))

            assertEquals(ReadingMode.WEBTOON, ReadingMode.fromDesktopMode(ReaderMode.WEBTOON))
            assertEquals(
                ReaderOrientation.LANDSCAPE,
                ReaderOrientation.fromPreference(ReaderOrientation.LANDSCAPE.flagValue),
            )
            assertNotNull(GeneralSettings.fromAppSettings(settingsStore.current))
            assertTrue(WebtoonDetection.isWebtoonSample(listOf(800 to 2000, 800 to 2100)))
            assertFalse(WebtoonDetection.isWebtoonSample(listOf(1200 to 1600, 1200 to 1600)))

            // All 5 tap-zone navigations + invert
            assertEquals(TapAction.MENU, resolveTapAction(TapZoneMode.DISABLED, 0.1f, 0.1f))
            assertEquals(TapAction.PREV, resolveTapAction(TapZoneMode.L_SHAPED, 0.1f, 0.5f))
            assertEquals(TapAction.NEXT, resolveTapAction(TapZoneMode.L_SHAPED, 0.9f, 0.5f))
            assertEquals(TapAction.NEXT, resolveTapAction(TapZoneMode.EDGE, 0.1f, 0.5f))
            assertEquals(TapAction.MENU, resolveTapAction(TapZoneMode.KINDLISH, 0.5f, 0.1f))
            assertEquals(TapAction.LEFT, resolveTapAction(TapZoneMode.RIGHT_AND_LEFT, 0.1f, 0.5f))
            assertEquals(0.9f to 0.2f, applyTappingInvert(0.1f, 0.2f, TappingInvertMode.HORIZONTAL))

            // MissingChapters + PageImageProcessing helpers
            assertEquals(2, calculateChapterGap(5.0, 2.0))
            assertEquals(1 to 2, computeDoublePagePair(1, 5, shift = true))
            assertNull(buildReaderColorFilter(grayscale = false, inverted = false))

            // ChapterLoader with temp CBZ (ArchivePageLoader) and temp directory (DirectoryPageLoader)
            val png = tinyPngBytes()
            val cbzFile = File(tempRoot, "ch1.cbz")
            ZipOutputStream(cbzFile.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("001.png"))
                zos.write(png)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("002.png"))
                zos.write(png)
                zos.closeEntry()
            }
            val dirChapter = File(tempRoot, "ch2_dir").apply { mkdirs() }
            File(dirChapter, "001.png").writeBytes(png)

            val ch1 = ChapterItem(id = 1L, mangaId = 10L, url = "/ch/1", name = "Ch 1", chapterNumber = 1.0)
            val ch2 = ChapterItem(id = 2L, mangaId = 10L, url = "/ch/2", name = "Ch 2", chapterNumber = 2.0)
            val rCh1 = ReaderChapter(ch1)
            val rCh2 = ReaderChapter(ch2)

            runBlocking {
                val cbzPages = loader.loadChapter(rCh1, cbzFile)
                assertEquals(2, cbzPages.size)
                assertTrue(rCh1.pageLoader is eu.kanade.tachiyomi.ui.reader.loader.DownloadPageLoader)
                val dirPages = loader.loadChapter(rCh2, dirChapter)
                assertEquals(1, dirPages.size)
                assertTrue(rCh2.pageLoader is eu.kanade.tachiyomi.ui.reader.loader.DownloadPageLoader)
            }

            // Viewers & configs
            val s = settingsStore.current
            assertNotNull(ViewerConfig.fromAppSettings(s))
            assertNotNull(ViewerSettings.fromAppSettings(s))
            assertNotNull(PagedSettings.fromAppSettings(s))
            val stripSettings = SimpleLongStripSettings.fromAppSettings(s)
            val viewerChapters = ViewerChapters(rCh1, null, rCh2)

            val pagerViewer = PagerViewers.createDoublePage(s)
            pagerViewer.setChapters(viewerChapters)
            assertEquals(2, pagerViewer.tracker.totalPages)
            assertEquals(1, pagerViewer.tracker.step(1, isDoublePage = false))
            val pagerAdapter = PagerViewerAdapter().apply { setChapters(viewerChapters) }
            assertEquals(3, pagerAdapter.items.size)

            val webtoonViewer = WebtoonViewer(stripSettings)
            webtoonViewer.setChapters(viewerChapters)
            assertEquals(3, webtoonViewer.adapter.items.size)

            // ReaderViewModel via DesktopAppState
            val mangaId = sqlDelight.upsertEntry(
                MediaEntry(mediaType = MediaType.MANGA, sourceId = 1L, url = "/m/1", title = "Test Manga"),
            )
            sqlDelight.upsertChaptersByMangaId(
                mangaId,
                listOf(ch1.copy(id = 0L, mangaId = mangaId), ch2.copy(id = 0L, mangaId = mangaId)),
            )
            val entry = sqlDelight.getEntryById(mangaId, MediaType.MANGA, extrasStore)!!
            val chapters = sqlDelight.getChaptersByMangaId(mangaId).map { row ->
                ChapterItem(
                    id = row.id,
                    mangaId = row.manga_id,
                    url = row.remote_url,
                    name = row.remote_name,
                    chapterNumber = row.remote_chapter_number,
                    scanlator = row.remote_scanlator,
                    read = row.user_read,
                    bookmark = row.user_bookmark,
                    lastPageRead = row.user_last_page_read,
                    dateFetch = row.state_date_fetch,
                    dateUpload = row.remote_date_upload,
                    dateUploadOverride = row.user_date_upload_override,
                    sourceOrder = row.remote_order,
                )
            }
            val appState = DesktopAppState(paths, settingsStore, sqlDelight, extrasStore)
            try {
                assertNotNull(appState.saveImageNotifier)
                assertNotNull(appState.chapterLoader)
                assertNotNull(appState.createReaderSettingsViewModel())
                val readerVm = appState.createReaderViewModel(entry, chapters)
                readerVm.openChapter(chapters.first())
                assertEquals(chapters.first().id, readerVm.state.value.viewerChapters?.currChapter?.chapter?.id)
                readerVm.saveProgress(chapters.first().id, 1, read = true)
                assertEquals(1, readerVm.state.value.currentPage)
                readerVm.toggleMenu()
                assertFalse(readerVm.state.value.menuVisible)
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
