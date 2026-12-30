package com.animetail.desktop

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreenState
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresViewModel
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonScreenState
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorScreenState
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.codeeditor.CodeEditScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorFileType
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.tachiyomi.crash.GlobalExceptionHandler
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.data.coil.AnimeCoverKeyer
import eu.kanade.tachiyomi.data.coil.AnimeImageFetcher
import eu.kanade.tachiyomi.data.coil.ExtensionIconFetcher
import eu.kanade.tachiyomi.data.coil.ExtensionIconRef
import eu.kanade.tachiyomi.data.coil.MangaCoverFetcher
import eu.kanade.tachiyomi.data.coil.MangaCoverKeyer
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.deeplink.anime.DeepLinkAnimeActivity
import eu.kanade.tachiyomi.ui.deeplink.manga.DeepLinkMangaActivity
import eu.kanade.tachiyomi.ui.more.NewUpdateScreenModel
import eu.kanade.tachiyomi.ui.stats.anime.AnimeStatsViewModel
import eu.kanade.tachiyomi.ui.stats.manga.MangaStatsViewModel
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.runBlocking
import mihon.app.di.AppGraph
import mihon.app.di.MihonViewModelFactory
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.domain.custombuttons.interactor.CreateCustomButton
import tachiyomi.domain.custombuttons.interactor.DeleteCustomButton
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.storage.service.StorageManager
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.ByteArrayInputStream
import java.io.File

class Flow10MoreSettingsStatsWiringTest {

    @TempDir
    lateinit var tempDir: File

    private fun bootstrap(): Quad<AppPaths, AndroidSqlDelightStore, DesktopExtrasStore, MihonViewModelFactory> {
        InjektBootstrap.initForTest(tempDir)
        val paths = AppPaths(tempDir).also { it.ensureDirectories() }
        val dbDir = File(tempDir, "sql").apply { mkdirs() }
        val sqlDelight = AndroidSqlDelightStore(dbDir)
        val extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        val settingsStore = SettingsStore(paths.settingsFile)
        val extManager = ExtensionManager(
            paths = paths,
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            localAnimeDirProvider = { paths.localAnimeDir },
            localMangaDirProvider = { paths.localMangaDir },
        )
        val network = Injekt.get<NetworkHelper>()
        AppGraph.reinitializeForTest(paths, sqlDelight, extrasStore, settingsStore, extManager, network)
        val vmf = AppGraph.resolve<MihonViewModelFactory>()
        return Quad(paths, sqlDelight, extrasStore, vmf)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    @Test
    fun `AppGraph resolves Flow 10 caches, storage, release, and custom button interactors`() {
        val (paths, db, extras, vmf) = bootstrap()
        db.use {
            extras.use {
                AppGraph.resolve<AnimeCoverCache>().shouldNotBeNull()
                AppGraph.resolve<MangaCoverCache>().shouldNotBeNull()
                AppGraph.resolve<AnimeBackgroundCache>().shouldNotBeNull()
                AppGraph.resolve<StorageManager>().shouldNotBeNull()
                AppGraph.resolve<GetApplicationRelease>().shouldNotBeNull()
                AppGraph.resolve<GetCustomButtons>().shouldNotBeNull()
                AppGraph.resolve<CreateCustomButton>().shouldNotBeNull()
                AppGraph.resolve<DeleteCustomButton>().shouldNotBeNull()

                vmf.create<AnimeStatsViewModel>().shouldNotBeNull()
                vmf.create<MangaStatsViewModel>().shouldNotBeNull()
                vmf.create<ExtensionStoresViewModel>().shouldNotBeNull()
                vmf.create<PlayerSettingsCustomButtonScreenModel>().shouldNotBeNull()
                vmf.create<PlayerSettingsEditorScreenModel>().shouldNotBeNull()

                val animeCache = AppGraph.resolve<AnimeCoverCache>()
                val custom = animeCache.getCustomCoverFile(42L)
                custom.absolutePath.startsWith(paths.rootDir.absolutePath) shouldBe true
            }
        }
    }

    @Test
    fun `AnimeStatsViewModel and MangaStatsViewModel compute accurate stats without unit bug`() {
        val (_, db, extras, vmf) = bootstrap()
        db.use {
            extras.use {
                val animeId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 0L,
                        url = "/local/anime/frieren",
                        title = "Frieren",
                        status = MediaStatus.COMPLETED,
                        favorite = true,
                    ),
                )
                db.upsertEpisodesByAnimeId(
                    animeId,
                    listOf(
                        EpisodeItem(
                            animeId = animeId,
                            url = "/ep/1",
                            name = "Ep 1",
                            seen = true,
                            totalSeconds = 1_440L,
                            lastSecondSeen = 1_440L,
                        ),
                        EpisodeItem(
                            animeId = animeId,
                            url = "/ep/2",
                            name = "Ep 2",
                            seen = false,
                        ),
                    ),
                )

                val mangaId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 0L,
                        url = "/local/manga/berserk",
                        title = "Berserk",
                        status = MediaStatus.ONGOING,
                        favorite = true,
                    ),
                )
                db.upsertChaptersByMangaId(
                    mangaId,
                    listOf(
                        ChapterItem(
                            mangaId = mangaId,
                            url = "/ch/1",
                            name = "Ch 1",
                            read = true,
                            lastPageRead = 45,
                        ),
                        ChapterItem(
                            mangaId = mangaId,
                            url = "/ch/2",
                            name = "Ch 2",
                            read = false,
                            lastPageRead = 12,
                        ),
                    ),
                )

                val animeVm = vmf.create<AnimeStatsViewModel>()
                val animeState = animeVm.state.value.shouldBeInstanceOf<StatsScreenState.SuccessAnime>()
                animeState.overview.libraryAnimeCount shouldBe 1
                animeState.overview.completedAnimeCount shouldBe 0
                animeState.titles.localAnimeCount shouldBe 1
                animeState.episodes.totalEpisodeCount shouldBe 2
                animeState.episodes.readEpisodeCount shouldBe 1
                animeState.trackers.meanScore.isNaN() shouldBe true

                val mangaVm = vmf.create<MangaStatsViewModel>()
                val mangaState = mangaVm.state.value.shouldBeInstanceOf<StatsScreenState.SuccessManga>()
                mangaState.overview.libraryMangaCount shouldBe 1
                mangaState.titles.localMangaCount shouldBe 1
                mangaState.chapters.totalChapterCount shouldBe 2
                mangaState.chapters.readChapterCount shouldBe 1
                mangaState.trackers.meanScore.isNaN() shouldBe true
                // Unit bug guard: page count must NOT be stuffed into totalReadDuration ms
                mangaState.overview.totalReadDuration shouldBe 0L
                mangaVm.totalPagesRead.value shouldBe 57L
            }
        }
    }

    @Test
    fun `Coil keyers and fetchers dispatch strictly by mediaType and inject temp CoverCache`() {
        val (_, db, extras, _) = bootstrap()
        db.use {
            extras.use {
                val animeCache = AppGraph.resolve<AnimeCoverCache>()
                val mangaCache = AppGraph.resolve<MangaCoverCache>()
                val options = Options(PlatformContext.INSTANCE)
                val imageLoader = ImageLoader.Builder(PlatformContext.INSTANCE).build()

                val animeEntry = MediaEntry(
                    id = 10L,
                    mediaType = MediaType.ANIME,
                    sourceId = 1L,
                    url = "/a/10",
                    title = "Anime 10",
                    thumbnailUrl = "https://example.com/a10.jpg",
                    lastModifiedAt = 100L,
                )
                val mangaEntry = MediaEntry(
                    id = 10L,
                    mediaType = MediaType.MANGA,
                    sourceId = 2L,
                    url = "/m/10",
                    title = "Manga 10",
                    thumbnailUrl = "https://example.com/m10.jpg",
                    lastModifiedAt = 100L,
                )

                val animeKeyer = AnimeCoverKeyer()
                val mangaKeyer = MangaCoverKeyer()
                animeKeyer.key(animeEntry, options)!! shouldStartWith "anime:10:"
                animeKeyer.key(mangaEntry, options).shouldBeNull()
                mangaKeyer.key(mangaEntry, options)!! shouldStartWith "manga:10:"
                mangaKeyer.key(animeEntry, options).shouldBeNull()

                animeCache.setCustomCoverToCache(10L, ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)))
                mangaCache.setCustomCoverToCache(10L, ByteArrayInputStream(byteArrayOf(5, 6, 7, 8)))

                val animeFactory = AnimeImageFetcher.Factory(animeCache)
                val mangaFactory = MangaCoverFetcher.Factory(mangaCache)
                animeFactory.create(mangaEntry, options, imageLoader).shouldBeNull()
                mangaFactory.create(animeEntry, options, imageLoader).shouldBeNull()

                val animeFetcher = animeFactory.create(animeEntry, options, imageLoader).shouldNotBeNull()
                val mangaFetcher = mangaFactory.create(mangaEntry, options, imageLoader).shouldNotBeNull()

                val iconFile = File(tempDir, "ext_icon.png").apply { writeBytes(byteArrayOf(9, 10, 11)) }
                val extFetcher = ExtensionIconFetcher.Factory().create(
                    ExtensionIconRef("eu.kanade.test", iconFile),
                    options,
                    imageLoader,
                )

                runBlocking {
                    animeFetcher.fetch().shouldBeInstanceOf<SourceFetchResult>()
                    mangaFetcher.fetch().shouldBeInstanceOf<SourceFetchResult>()
                    extFetcher.fetch().shouldBeInstanceOf<SourceFetchResult>()
                }
            }
        }
    }

    @Test
    fun `DeepLink query parsing, NewUpdateScreenModel, and GlobalExceptionHandler work cleanly`() {
        DeepLinkAnimeActivity.extractQuery("animetail://anime") shouldBe ""
        DeepLinkAnimeActivity.extractQuery("animetail://anime/123") shouldBe "123"
        DeepLinkAnimeActivity.extractQuery("animetail://anime?q=Sousou%20no%20Frieren") shouldBe "Sousou no Frieren"

        DeepLinkMangaActivity.extractQuery("animetail://manga") shouldBe ""
        DeepLinkMangaActivity.extractQuery("animetail://manga/456") shouldBe "456"
        DeepLinkMangaActivity.extractQuery("animetail://manga?q=Berserk") shouldBe "Berserk"

        val updateModel = NewUpdateScreenModel(
            versionName = "v0.99.0",
            changelogInfo = "Changes",
            releaseUrl = "https://example.com/release",
        )
        updateModel.state.value.isDownloading shouldBe false
        updateModel.setDownloading(true)
        updateModel.state.value.isDownloading shouldBe true

        val paths = AppPaths(tempDir).also { it.ensureDirectories() }
        var captured: Throwable? = null
        val handler = GlobalExceptionHandler(paths) { captured = it }
        val boom = IllegalStateException("flow10 test crash")
        handler.uncaughtException(Thread.currentThread(), boom)
        captured shouldBe boom
        val crashLog = File(paths.logsDir, "crash.log")
        crashLog.exists() shouldBe true
        crashLog.readText(Charsets.UTF_8) shouldContain "flow10 test crash"
    }

    @Test
    fun `Settings editor, code edit, custom button, and extension store ViewModels transition state`() {
        val mpvDir = File(tempDir, "mpv").apply { mkdirs() }
        val editorVm = PlayerSettingsEditorScreenModel(mpvDir)
        val created = editorVm.createFile("mpv", EditorFileType.CONF)
        created.name shouldBe "mpv.conf"
        val editorState = editorVm.state.value.shouldBeInstanceOf<PlayerEditorScreenState.Success>()
        editorState.files.shouldHaveSize(1)

        val codeVm = CodeEditScreenModel(created)
        codeVm.updateContent("hwdec=auto")
        codeVm.state.value.isModified shouldBe true
        codeVm.save() shouldBe true
        codeVm.state.value.isModified shouldBe false
        created.readText(Charsets.UTF_8) shouldBe "hwdec=auto"

        editorVm.deleteFile(editorState.files.first())
        (editorVm.state.value as PlayerEditorScreenState.Success).files.shouldHaveSize(0)

        var persistedButtons = 0
        val btnVm = PlayerSettingsCustomButtonScreenModel(onPersist = { persistedButtons = it.size })
        btnVm.createCustomButton(name = "Skip OP", content = "seek 85")
        val btnState = btnVm.state.value.shouldBeInstanceOf<CustomButtonScreenState.Success>()
        btnState.customButtons.shouldHaveSize(1)
        persistedButtons shouldBe 1
        val btnId = btnState.customButtons.first().id
        btnVm.toggleFavorite(btnId)
        (btnVm.state.value as CustomButtonScreenState.Success).customButtons.first().isFavorite shouldBe true
        btnVm.editCustomButton(btnId, "Skip Intro", "seek 90", "", "")
        (btnVm.state.value as CustomButtonScreenState.Success).customButtons.first().name shouldBe "Skip Intro"
        btnVm.deleteCustomButton(btnId)
        (btnVm.state.value as CustomButtonScreenState.Success).customButtons.shouldHaveSize(0)
        persistedButtons shouldBe 0

        var persistedStores = 0
        val storeVm = ExtensionStoresViewModel(onPersistStores = { persistedStores = it.size })
        storeVm.addStore("https://repo.example.com/index.min.json", "Example Repo")
        val storeState = storeVm.state.value.shouldBeInstanceOf<ExtensionStoresScreenState.Success>()
        storeState.stores.shouldHaveSize(1)
        persistedStores shouldBe 1
        storeVm.deleteStore("https://repo.example.com/index.min.json")
        (storeVm.state.value as ExtensionStoresScreenState.Success).stores.shouldHaveSize(0)
        persistedStores shouldBe 0
    }
}
