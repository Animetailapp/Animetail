package com.animetail.desktop

import aniyomi.core.common.torrent.TorrentPreferences
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.sync.SyncPreferences
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.tachiyomi.core.security.PrivacyPreferences
import eu.kanade.tachiyomi.core.security.SecurityPreferences
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.ui.player.settings.AdvancedPlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import mihon.app.di.AppGraph
import mihon.domain.database.repository.DatabaseRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.storage.FolderProvider
import tachiyomi.data.DatabaseBindings
import tachiyomi.domain.backup.service.BackupPreferences
import tachiyomi.domain.category.anime.interactor.CreateAnimeCategoryWithName
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.anime.repository.AnimeCategoryRepository
import tachiyomi.domain.category.manga.interactor.CreateMangaCategoryWithName
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.manga.repository.MangaCategoryRepository
import tachiyomi.domain.custombuttons.interactor.CreateCustomButton
import tachiyomi.domain.custombuttons.interactor.DeleteCustomButton
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.custombuttons.repository.CustomButtonRepository
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.items.episode.segment.interactor.GetEpisodeSegments
import tachiyomi.domain.items.episode.segment.interactor.SetEpisodeSegments
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.items.episode.segment.repository.EpisodeSegmentRepository
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.domain.storage.service.StoragePreferences
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.interactor.UpsertAnimeTrack
import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository
import tachiyomi.domain.track.manga.repository.MangaTrackRepository
import tachiyomi.domain.upcoming.service.UpcomingPreferences
import tachiyomi.domain.updates.anime.repository.AnimeUpdatesRepository
import tachiyomi.domain.updates.manga.repository.MangaUpdatesRepository
import tachiyomi.domain.updates.service.UpdatesPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

class AppGraphFoundationTest {

    @TempDir
    lateinit var tempDir: File

    private fun bootstrap(): Pair<AndroidSqlDelightStore, DesktopExtrasStore> {
        InjektBootstrap.initForTest(tempDir)
        val paths = AppPaths(tempDir)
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
        return sqlDelight to extrasStore
    }

    @Test
    fun `AppGraph initializes and resolves prefs, storage, handlers, repos, and interactors`() {
        val (sqlDelight, extrasStore) = bootstrap()
        sqlDelight.use {
            extrasStore.use {
                AppGraph.isInitialized shouldBe true
                AppGraph.registeredPreferencesCount shouldBeGreaterThanOrEqual 25
                AppGraph.registeredRepositoriesCount shouldBeGreaterThanOrEqual 30
                AppGraph.registeredInteractorsCount shouldBeGreaterThanOrEqual 150

                // Preferences
                AppGraph.resolve<PreferenceStore>().shouldNotBeNull()
                AppGraph.resolve<BasePreferences>().shouldNotBeNull()
                AppGraph.resolve<UiPreferences>().shouldNotBeNull()
                AppGraph.resolve<TrackPreferences>().shouldNotBeNull()
                AppGraph.resolve<ReaderPreferences>().shouldNotBeNull()
                AppGraph.resolve<PlayerPreferences>().shouldNotBeNull()
                AppGraph.resolve<AudioPreferences>().shouldNotBeNull()
                AppGraph.resolve<SubtitlePreferences>().shouldNotBeNull()
                AppGraph.resolve<DecoderPreferences>().shouldNotBeNull()
                AppGraph.resolve<GesturePreferences>().shouldNotBeNull()
                AppGraph.resolve<CastSubtitlePreferences>().shouldNotBeNull()
                AppGraph.resolve<AdvancedPlayerPreferences>().shouldNotBeNull()
                AppGraph.resolve<LibraryPreferences>().shouldNotBeNull()
                AppGraph.resolve<DownloadPreferences>().shouldNotBeNull()
                AppGraph.resolve<BackupPreferences>().shouldNotBeNull()
                AppGraph.resolve<StoragePreferences>().shouldNotBeNull()
                AppGraph.resolve<NetworkPreferences>().shouldNotBeNull()
                AppGraph.resolve<SecurityPreferences>().shouldNotBeNull()
                AppGraph.resolve<PrivacyPreferences>().shouldNotBeNull()
                AppGraph.resolve<TorrentPreferences>().shouldNotBeNull()
                AppGraph.resolve<SourcePreferences>().shouldNotBeNull()
                AppGraph.resolve<ConnectionsPreferences>().shouldNotBeNull()
                AppGraph.resolve<SyncPreferences>().shouldNotBeNull()
                AppGraph.resolve<UpcomingPreferences>().shouldNotBeNull()
                AppGraph.resolve<UpdatesPreferences>().shouldNotBeNull()

                // Storage & DB Handlers & Repositories
                AppGraph.resolve<FolderProvider>().shouldNotBeNull()
                AppGraph.resolve<StorageManager>().shouldNotBeNull()
                AppGraph.resolve<DatabaseBindings>().sqlDelight shouldBe sqlDelight
                AppGraph.resolve<DatabaseBindings>().extrasStore shouldBe extrasStore
                AppGraph.resolve<DatabaseRepository>().shouldNotBeNull()
                AppGraph.resolve<AnimeRepository>().shouldNotBeNull()
                AppGraph.resolve<MangaRepository>().shouldNotBeNull()
                AppGraph.resolve<EpisodeRepository>().shouldNotBeNull()
                AppGraph.resolve<ChapterRepository>().shouldNotBeNull()
                AppGraph.resolve<AnimeCategoryRepository>().shouldNotBeNull()
                AppGraph.resolve<MangaCategoryRepository>().shouldNotBeNull()
                AppGraph.resolve<AnimeHistoryRepository>().shouldNotBeNull()
                AppGraph.resolve<MangaHistoryRepository>().shouldNotBeNull()
                AppGraph.resolve<AnimeTrackRepository>().shouldNotBeNull()
                AppGraph.resolve<MangaTrackRepository>().shouldNotBeNull()
                AppGraph.resolve<AnimeUpdatesRepository>().shouldNotBeNull()
                AppGraph.resolve<MangaUpdatesRepository>().shouldNotBeNull()
                AppGraph.resolve<CustomButtonRepository>().shouldNotBeNull()
                AppGraph.resolve<EpisodeSegmentRepository>().shouldNotBeNull()
                AppGraph.resolve<GetApplicationRelease>().shouldNotBeNull()
            }
        }
    }

    @Test
    fun `Android repositories and interactors perform real DB round-trips`() = runBlocking {
        val (db, extras) = bootstrap()
        db.use {
            extras.use {
                val animeId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = 100L,
                        url = "/anime/frieren",
                        title = "Frieren",
                        favorite = true,
                    ),
                )
                val mangaId = db.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = 200L,
                        url = "/manga/berserk",
                        title = "Berserk",
                        favorite = true,
                    ),
                )

                // Anime & Manga interactors
                AppGraph.resolve<GetAnime>().await(animeId).shouldNotBeNull().title shouldBe "Frieren"
                AppGraph.resolve<GetManga>().await(mangaId).shouldNotBeNull().title shouldBe "Berserk"
                AppGraph.resolve<GetLibraryAnime>().await().shouldHaveSize(1)
                AppGraph.resolve<GetLibraryManga>().await().shouldHaveSize(1)

                // Categories
                AppGraph.resolve<CreateAnimeCategoryWithName>().await("Watching")
                AppGraph.resolve<CreateMangaCategoryWithName>().await("Reading")
                AppGraph.resolve<GetAnimeCategories>().await().any { it.name == "Watching" } shouldBe true
                AppGraph.resolve<GetMangaCategories>().await().any { it.name == "Reading" } shouldBe true

                // Custom Buttons
                val initialBtnCount = AppGraph.resolve<GetCustomButtons>().getAll().size
                AppGraph.resolve<CreateCustomButton>().await(
                    name = "Skip OP",
                    content = "seek 85",
                    longPressContent = "",
                    onStartup = "",
                )
                val buttons = AppGraph.resolve<GetCustomButtons>().getAll()
                buttons.shouldHaveSize(initialBtnCount + 1)
                val skipBtn = buttons.first { it.name == "Skip OP" }
                AppGraph.resolve<DeleteCustomButton>().await(skipBtn.id)
                AppGraph.resolve<GetCustomButtons>().getAll().shouldHaveSize(initialBtnCount)

                // Tracks
                AppGraph.resolve<UpsertAnimeTrack>().await(
                    AnimeTrack(
                        id = 0L,
                        animeId = animeId,
                        trackerId = 1L,
                        remoteId = 52991L,
                        libraryId = null,
                        title = "Sousou no Frieren",
                        lastEpisodeSeen = 12.0,
                        totalEpisodes = 28L,
                        status = 1L,
                        score = 9.0,
                        remoteUrl = "",
                        startDate = 0L,
                        finishDate = 0L,
                        private = false,
                    ),
                )
                AppGraph.resolve<GetAnimeTracks>().await(animeId).shouldHaveSize(1)

                // Episode segments
                AppGraph.resolve<SetEpisodeSegments>().await(
                    episodeId = 42L,
                    source = EpisodeSegment.Source.Detected,
                    segments = listOf(
                        EpisodeSegment(
                            episodeId = 42L,
                            type = EpisodeSegment.Type.Opening,
                            source = EpisodeSegment.Source.Detected,
                            startMs = 10_000L,
                            endMs = 95_000L,
                            fileSize = 1024L,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    ),
                )
                AppGraph.resolve<GetEpisodeSegments>().await(42L).shouldHaveSize(1)
            }
        }
    }
}
