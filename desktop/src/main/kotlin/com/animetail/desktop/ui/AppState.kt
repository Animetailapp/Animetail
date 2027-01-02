package com.animetail.desktop.ui

import androidx.compose.material3.SnackbarHostState
import com.animetail.desktop.connections.DiscordRpcConfig
import com.animetail.desktop.connections.DiscordRpcService
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.CrashLogger
import com.animetail.desktop.core.DohProviderOption
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupPreview
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.download.DownloadManager
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LibraryUpdateProgress
import com.animetail.desktop.extensions.LibraryUpdater
import com.animetail.desktop.extensions.MigrationService
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.network.AutoBackupScheduler
import com.animetail.desktop.network.DataSaverService
import com.animetail.desktop.network.DohHelper
import com.animetail.desktop.network.FlareSolverrConfig
import com.animetail.desktop.network.FlareSolverrInterceptor
import com.animetail.desktop.network.GoogleDriveSyncService
import com.animetail.desktop.network.SyncYomiClient
import com.animetail.desktop.network.SyncYomiConfig
import com.animetail.desktop.player.MpvPlayerController
import com.animetail.desktop.track.AniListMediaItem
import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.AniSkipService
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.TmdbMediaItem
import com.animetail.desktop.track.TmdbService
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Headers.Companion.toHeaders
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.net.InetAddress
import java.security.MessageDigest

data class AppUpdateRelease(
    val versionTag: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
)

sealed interface DesktopRoute {
    data object Home : DesktopRoute
    data class Library(val mediaType: MediaType = MediaType.ANIME) : DesktopRoute
    data object Updates : DesktopRoute
    data class Browse(val initialQuery: String = "", val initialTab: Int = 0) : DesktopRoute
    data object History : DesktopRoute
    data object More : DesktopRoute
    data class Settings(val initialCategory: String? = null) : DesktopRoute
    data object Stats : DesktopRoute
    data object Storage : DesktopRoute
    data object DownloadQueue : DesktopRoute
    data object DownloadsLibrary : DesktopRoute
    data object LibraryUpdateErrors : DesktopRoute
    data class Migration(val entry: MediaEntry? = null) : DesktopRoute
    data object CategoriesManager : DesktopRoute
    data class NewUpdate(val release: AppUpdateRelease) : DesktopRoute
    data object NetworkStream : DesktopRoute
    data object CustomButtons : DesktopRoute
    data object ExtensionStores : DesktopRoute
    data object MpvEditor : DesktopRoute
    data class DeepLink(
        val type: eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType,
        val query: String,
    ) : DesktopRoute
    data class SourceCatalog(
        val source: DesktopSourceDescriptor,
        val initialQuery: String = "",
    ) : DesktopRoute
    data class SourceFeed(val source: DesktopSourceDescriptor) : DesktopRoute
    data class Detail(val entry: MediaEntry) : DesktopRoute
    data class Player(
        val entry: MediaEntry,
        val episode: EpisodeItem,
        val allEpisodes: List<EpisodeItem>,
        val directStreamVideo: Video? = null,
    ) : DesktopRoute
    data class Reader(
        val entry: MediaEntry,
        val chapter: ChapterItem,
        val allChapters: List<ChapterItem>,
    ) : DesktopRoute
}

data class ActiveVideoPicker(
    val entry: MediaEntry,
    val episode: EpisodeItem,
    val allEpisodes: List<EpisodeItem>,
)

data class PendingBackupRestore(
    val file: File,
    val preview: BackupPreview,
)

data class DropFileClassification(
    val apkFiles: List<File>,
    val backupFiles: List<File>,
    val unsupportedFiles: List<File>,
)

fun isSupportedBackupFile(file: File): Boolean {
    val lower = file.name.lowercase()
    return lower.endsWith(".tachibk") || lower.endsWith(".proto.gz") || lower.endsWith(".backup")
}

fun classifyDroppedFiles(files: List<File>): DropFileClassification {
    val apks = mutableListOf<File>()
    val backups = mutableListOf<File>()
    val unsupported = mutableListOf<File>()
    files.filter { it.isFile }.forEach { file ->
        when {
            file.extension.equals("apk", ignoreCase = true) -> apks.add(file)
            isSupportedBackupFile(file) -> backups.add(file)
            else -> unsupported.add(file)
        }
    }
    return DropFileClassification(apks, backups, unsupported)
}

class DesktopAppState(
    val paths: AppPaths,
    val settingsStore: SettingsStore,
    val sqlDelight: AndroidSqlDelightStore,
    val extrasStore: DesktopExtrasStore,
) {
    val dbChanges: StateFlow<Long> get() = sqlDelight.changes

    init {
        runCatching { sqlDelight.migrateFromLegacySqliteFile(paths.databaseFile, extrasStore) }
    }
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        CrashLogger.log(paths, "DesktopAppState.scope", throwable)
        runCatching {
            val detail = throwable.message?.take(120) ?: throwable::class.simpleName ?: "Error"
            showMessage("Error: $detail")
        }
    }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    val networkHelper: NetworkHelper by lazy { Injekt.get() }
    val customClient: OkHttpClient by lazy { buildCustomClient() }

    val aniListService: AniListService by lazy {
        appGraph.getOrNull<AniListService>() ?: AniListService(networkHelper.client)
    }

    @Volatile
    private var malServiceInitialized = false
    val malService: MyAnimeListService by lazy {
        malServiceInitialized = true
        appGraph.getOrNull<MyAnimeListService>() ?: MyAnimeListService(networkHelper.client)
    }
    val trackerManager: UnifiedTrackerManager by lazy {
        appGraph.getOrNull<UnifiedTrackerManager>()
            ?: UnifiedTrackerManager(networkHelper.client, settingsStore, aniListService, malService)
    }
    val tmdbService: TmdbService by lazy { trackerManager.tmdbService }
    val aniSkipService: AniSkipService by lazy { trackerManager.aniSkipService }
    val syncYomiClient: SyncYomiClient by lazy { SyncYomiClient(networkHelper.client) }
    val googleDriveSyncService: GoogleDriveSyncService by lazy { GoogleDriveSyncService(networkHelper.client) }
    val dataSaverService: DataSaverService by lazy { DataSaverService(networkHelper.client) }

    val mpvController = MpvPlayerController(scope)
    val extensionManager = ExtensionManager(
        paths = paths,
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
        localAnimeDirProvider = {
            val custom = settingsStore.current.localAnimeDir
            if (custom.isNotBlank()) File(custom) else paths.localAnimeDir
        },
        localMangaDirProvider = {
            val custom = settingsStore.current.localMangaDir
            if (custom.isNotBlank()) File(custom) else paths.localMangaDir
        },
    )

    val downloadManager: DownloadManager = DownloadManager(
        scope = scope,
        paths = paths,
        settingsStore = settingsStore,
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
        extensionManager = extensionManager,
        client = networkHelper.client,
    )

    val libraryUpdater: LibraryUpdater = LibraryUpdater(
        scope = scope,
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
        extensionManager = extensionManager,
        settingsProvider = { settingsStore.current },
        onUpdateFinished = { _ ->
            if (settingsStore.current.syncAfterLibraryUpdate) {
                triggerConfiguredSyncDebounced()
            }
        },
    ) { entry, newEps, newChs ->
        val s = settingsStore.current
        val override = s.perEntryAutoDownload[entry.id] ?: 0
        val categoryAllowed =
            (
                s.autoDownloadIncludedCategories.isEmpty() ||
                    entry.categoryIds.any { it in s.autoDownloadIncludedCategories }
                ) &&
                (
                    s.autoDownloadExcludedCategories.isEmpty() ||
                        entry.categoryIds.none { it in s.autoDownloadExcludedCategories }
                    )
        val shouldAutoDownload = when (override) {
            1 -> true
            -1 -> false
            else -> s.autoDownloadNew && categoryAllowed
        }
        if (shouldAutoDownload) {
            val filteredEps = newEps
                .filter { s.downloadFillermarkedItems || !it.fillermark }
                .filter { !s.downloadNewUnseenEpisodesOnly || !it.seen }
            val filteredChs = newChs.filter { !s.downloadNewUnreadChaptersOnly || !it.read }
            if (filteredEps.isNotEmpty()) downloadManager.enqueueEpisodes(entry, filteredEps)
            if (filteredChs.isNotEmpty()) downloadManager.enqueueChapters(entry, filteredChs)
        }
        val newCount = newEps.size + newChs.size
        if (newCount > 0) {
            val strings = LocaleManager.currentStrings.value
            val unit = if (entry.mediaType == MediaType.ANIME) {
                strings.getOrDefault("episodes", "Episodes")
            } else {
                strings.getOrDefault("chapters", "Chapters")
            }
            notifyDesktop(entry.effectiveTitle, "+$newCount $unit")
        }
    }

    val migrationService: MigrationService = MigrationService(sqlDelight, extrasStore, extensionManager)

    val appGraph: mihon.app.di.AppGraph = mihon.app.di.AppGraph.also { graph ->
        graph.initialize(
            paths = paths,
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            settingsStore = settingsStore,
            extensionManager = extensionManager,
            networkHelper = networkHelper,
            scope = scope,
            downloadManager = downloadManager,
        )
    }
    val preferenceStore: tachiyomi.core.common.preference.PreferenceStore by lazy { appGraph.resolve() }
    val storageManager: tachiyomi.domain.storage.service.StorageManager by lazy { appGraph.resolve() }
    val animeDatabaseHandler: tachiyomi.data.handlers.anime.AnimeDatabaseHandler by lazy { appGraph.resolve() }
    val mangaDatabaseHandler: tachiyomi.data.handlers.manga.MangaDatabaseHandler by lazy { appGraph.resolve() }
    val animeRepository: tachiyomi.domain.entries.anime.repository.AnimeRepository by lazy { appGraph.resolve() }
    val mangaRepository: tachiyomi.domain.entries.manga.repository.MangaRepository by lazy { appGraph.resolve() }
    val episodeRepository: tachiyomi.domain.items.episode.repository.EpisodeRepository by lazy { appGraph.resolve() }
    val chapterRepository: tachiyomi.domain.items.chapter.repository.ChapterRepository by lazy { appGraph.resolve() }
    val animeCategoryRepository: tachiyomi.domain.category.anime.repository.AnimeCategoryRepository by lazy {
        appGraph.resolve()
    }
    val mangaCategoryRepository: tachiyomi.domain.category.manga.repository.MangaCategoryRepository by lazy {
        appGraph.resolve()
    }
    val animeHistoryRepository: tachiyomi.domain.history.anime.repository.AnimeHistoryRepository by lazy {
        appGraph.resolve()
    }
    val mangaHistoryRepository: tachiyomi.domain.history.manga.repository.MangaHistoryRepository by lazy {
        appGraph.resolve()
    }
    val animeUpdatesRepository: tachiyomi.domain.updates.anime.repository.AnimeUpdatesRepository by lazy {
        appGraph.resolve()
    }
    val mangaUpdatesRepository: tachiyomi.domain.updates.manga.repository.MangaUpdatesRepository by lazy {
        appGraph.resolve()
    }
    val animeTrackRepository: tachiyomi.domain.track.anime.repository.AnimeTrackRepository by lazy {
        appGraph.resolve()
    }
    val mangaTrackRepository: tachiyomi.domain.track.manga.repository.MangaTrackRepository by lazy {
        appGraph.resolve()
    }
    val customButtonRepository: tachiyomi.domain.custombuttons.repository.CustomButtonRepository by lazy {
        appGraph.resolve()
    }
    val episodeSegmentRepository: tachiyomi.domain.items.episode.segment.repository.EpisodeSegmentRepository by lazy {
        appGraph.resolve()
    }
    val getLibraryAnime: tachiyomi.domain.entries.anime.interactor.GetLibraryAnime by lazy { appGraph.resolve() }
    val getLibraryManga: tachiyomi.domain.entries.manga.interactor.GetLibraryManga by lazy { appGraph.resolve() }
    val getAnimeCategories: tachiyomi.domain.category.anime.interactor.GetAnimeCategories by lazy { appGraph.resolve() }
    val getMangaCategories: tachiyomi.domain.category.manga.interactor.GetMangaCategories by lazy { appGraph.resolve() }
    val getCustomButtons: tachiyomi.domain.custombuttons.interactor.GetCustomButtons by lazy { appGraph.resolve() }
    val getApplicationRelease: tachiyomi.domain.release.interactor.GetApplicationRelease by lazy { appGraph.resolve() }
    val animeExtensionManager: eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager by lazy { appGraph.resolve() }
    val mangaExtensionManager: eu.kanade.tachiyomi.extension.manga.MangaExtensionManager by lazy { appGraph.resolve() }
    val extensionUpdateNotifier: eu.kanade.tachiyomi.extension.ExtensionUpdateNotifier by lazy { appGraph.resolve() }
    val viewModelFactory: mihon.app.di.MihonViewModelFactory by lazy { appGraph.resolve() }
    val getAnimeExtensionsByType: eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionsByType by lazy {
        appGraph.resolve()
    }
    val getMangaExtensionsByType: eu.kanade.domain.extension.manga.interactor.GetMangaExtensionsByType by lazy {
        appGraph.resolve()
    }
    val getAnimeExtensionLanguages: eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionLanguages by lazy {
        appGraph.resolve()
    }
    val getMangaExtensionLanguages: eu.kanade.domain.extension.manga.interactor.GetMangaExtensionLanguages by lazy {
        appGraph.resolve()
    }
    val trustAnimeExtension: eu.kanade.domain.extension.anime.interactor.TrustAnimeExtension by lazy {
        appGraph.resolve()
    }
    val trustMangaExtension: eu.kanade.domain.extension.manga.interactor.TrustMangaExtension by lazy {
        appGraph.resolve()
    }
    val getEnabledAnimeSources: eu.kanade.domain.source.anime.interactor.GetEnabledAnimeSources by lazy {
        appGraph.resolve()
    }
    val getEnabledMangaSources: eu.kanade.domain.source.manga.interactor.GetEnabledMangaSources by lazy {
        appGraph.resolve()
    }
    val animeCastController: eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController by lazy {
        appGraph.resolve()
    }
    val playerPreferences: eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences by lazy { appGraph.resolve() }
    val audioPreferences: eu.kanade.tachiyomi.ui.player.settings.AudioPreferences by lazy { appGraph.resolve() }
    val subtitlePreferences: eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences by lazy { appGraph.resolve() }
    val decoderPreferences: eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences by lazy { appGraph.resolve() }
    val gesturePreferences: eu.kanade.tachiyomi.ui.player.settings.GesturePreferences by lazy { appGraph.resolve() }
    val castSubtitlePreferences: eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences by lazy {
        appGraph.resolve()
    }
    val castManager: eu.kanade.tachiyomi.ui.player.CastManager by lazy { appGraph.resolve() }
    val dlnaCastService: com.animetail.desktop.player.DlnaCastService by lazy { appGraph.resolve() }
    val lanStreamRelay: com.animetail.desktop.player.LanStreamRelay by lazy { appGraph.resolve() }
    val dlnaPlayback: eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPlayback by lazy { appGraph.resolve() }
    val directCastController: eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController by lazy {
        appGraph.resolve()
    }
    val torrentStreamService: com.animetail.desktop.player.TorrentStreamService by lazy { appGraph.resolve() }
    val torrentServerService: eu.kanade.tachiyomi.data.torrent.service.TorrentServerService by lazy {
        appGraph.resolve()
    }
    val httpServerService: eu.kanade.tachiyomi.data.player.service.HttpServerService by lazy { appGraph.resolve() }
    val libraryExporter: eu.kanade.tachiyomi.data.export.LibraryExporter by lazy { appGraph.resolve() }
    val imageSaver: eu.kanade.tachiyomi.data.saver.ImageSaver by lazy { appGraph.resolve() }
    val appUpdateChecker: eu.kanade.tachiyomi.data.updater.AppUpdateChecker by lazy { appGraph.resolve() }
    val torrentServerUtils: aniyomi.core.common.torrent.TorrentServerUtils by lazy { appGraph.resolve() }
    val opDetectJob: eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob by lazy { appGraph.resolve() }
    val trackSelect: eu.kanade.tachiyomi.ui.player.utils.TrackSelect by lazy { appGraph.resolve() }
    val aniSkipApi: eu.kanade.tachiyomi.ui.player.utils.AniSkipApi by lazy { appGraph.resolve() }
    val animeCoverCache: eu.kanade.tachiyomi.data.cache.AnimeCoverCache by lazy { appGraph.resolve() }
    val mangaCoverCache: eu.kanade.tachiyomi.data.cache.MangaCoverCache by lazy { appGraph.resolve() }
    val animeBackgroundCache: eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache by lazy { appGraph.resolve() }

    fun createAnimeStatsViewModel(): eu.kanade.tachiyomi.ui.stats.anime.AnimeStatsViewModel =
        viewModelFactory.create()

    fun createMangaStatsViewModel(): eu.kanade.tachiyomi.ui.stats.manga.MangaStatsViewModel =
        viewModelFactory.create()

    fun createDeepLinkAnimeScreenModel(): eu.kanade.tachiyomi.ui.deeplink.anime.DeepLinkAnimeScreenModel =
        eu.kanade.tachiyomi.ui.deeplink.anime.DeepLinkAnimeScreenModel(this)

    fun createDeepLinkMangaViewModel(): eu.kanade.tachiyomi.ui.deeplink.manga.DeepLinkMangaViewModel =
        eu.kanade.tachiyomi.ui.deeplink.manga.DeepLinkMangaViewModel(this)

    fun createNewUpdateScreenModel(release: AppUpdateRelease): eu.kanade.tachiyomi.ui.more.NewUpdateScreenModel =
        eu.kanade.tachiyomi.ui.more.NewUpdateScreenModel(
            versionName = release.versionTag,
            changelogInfo = release.notes,
            releaseUrl = release.releaseUrl,
        )

    fun createPlayerViewModel(): eu.kanade.tachiyomi.ui.player.PlayerViewModel =
        viewModelFactory.create<eu.kanade.tachiyomi.ui.player.PlayerViewModel>().also { vm ->
            vm.mpvController = mpvController
        }

    fun createAnimeViewModel(entry: MediaEntry): eu.kanade.tachiyomi.ui.entries.anime.AnimeViewModel =
        eu.kanade.tachiyomi.ui.entries.anime.AnimeViewModel(this, entry)

    fun createMangaViewModel(entry: MediaEntry): eu.kanade.tachiyomi.ui.entries.manga.MangaViewModel =
        eu.kanade.tachiyomi.ui.entries.manga.MangaViewModel(this, entry)

    fun createAnimeImageScreenModel(entry: MediaEntry): eu.kanade.tachiyomi.ui.entries.anime.AnimeImageScreenModel =
        eu.kanade.tachiyomi.ui.entries.anime.AnimeImageScreenModel(this, entry)

    fun createMangaCoverViewModel(entry: MediaEntry): eu.kanade.tachiyomi.ui.entries.manga.MangaCoverViewModel =
        eu.kanade.tachiyomi.ui.entries.manga.MangaCoverViewModel(this, entry)

    val saveImageNotifier: eu.kanade.tachiyomi.ui.reader.SaveImageNotifier by lazy { appGraph.resolve() }
    val chapterLoader: eu.kanade.tachiyomi.ui.reader.loader.ChapterLoader by lazy { appGraph.resolve() }

    fun createReaderViewModel(
        entry: MediaEntry,
        allChapters: List<ChapterItem>,
    ): eu.kanade.tachiyomi.ui.reader.ReaderViewModel =
        eu.kanade.tachiyomi.ui.reader.ReaderViewModel(this, entry, allChapters)

    fun createReaderSettingsViewModel(): eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel =
        viewModelFactory.create()

    // Flow 6: Library update jobs/notifiers & ViewModels
    val animeLibraryUpdateNotifier: eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateNotifier by lazy {
        appGraph.resolve()
    }
    val animeLibraryUpdateJob: eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob by lazy {
        appGraph.resolve()
    }
    val animeMetadataUpdateJob: eu.kanade.tachiyomi.data.library.anime.AnimeMetadataUpdateJob by lazy {
        appGraph.resolve()
    }
    val mangaLibraryUpdateNotifier: eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateNotifier by lazy {
        appGraph.resolve()
    }
    val mangaLibraryUpdateJob: eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob by lazy {
        appGraph.resolve()
    }
    val mangaMetadataUpdateJob: eu.kanade.tachiyomi.data.library.manga.MangaMetadataUpdateJob by lazy {
        appGraph.resolve()
    }

    fun createAnimeLibraryViewModel(): eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryViewModel =
        viewModelFactory.create()

    fun createAnimeLibrarySettingsViewModel(): eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySettingsViewModel =
        viewModelFactory.create()

    fun createMangaLibraryViewModel(): eu.kanade.tachiyomi.ui.library.manga.MangaLibraryViewModel =
        viewModelFactory.create()

    fun createMangaLibrarySettingsViewModel(): eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySettingsViewModel =
        viewModelFactory.create()

    fun createAnimeUpdatesViewModel(): eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesViewModel =
        viewModelFactory.create()

    fun createMangaUpdatesViewModel(): eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesViewModel =
        viewModelFactory.create()

    fun createUpdatesSettingsViewModel(): eu.kanade.tachiyomi.ui.updates.UpdatesSettingsViewModel =
        viewModelFactory.create()

    fun createAnimeHistoryViewModel(): eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel =
        viewModelFactory.create()

    fun createMangaHistoryViewModel(): eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel =
        viewModelFactory.create()

    fun createAnimeCategoryScreenModel(): eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenModel =
        viewModelFactory.create()

    fun createMangaCategoryScreenModel(): eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenModel =
        viewModelFactory.create()

    fun createHomeFeedScreenModel(): eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel =
        viewModelFactory.create()

    fun createLibraryUpdateErrorsViewModel(): eu.kanade.tachiyomi.ui.libraryupdateerror.LibraryUpdateErrorsViewModel =
        viewModelFactory.create()

    fun createMigrateAnimeViewModel(): eu.kanade.tachiyomi.ui.browse.anime.migration.anime.MigrateAnimeViewModel =
        eu.kanade.tachiyomi.ui.browse.anime.migration.anime.MigrateAnimeViewModel(this)

    fun createMigrateMangaViewModel(): eu.kanade.tachiyomi.ui.browse.manga.migration.manga.MigrateMangaViewModel =
        eu.kanade.tachiyomi.ui.browse.manga.migration.manga.MigrateMangaViewModel(this)

    fun createUpcomingAnimeViewModel(): mihon.feature.upcoming.anime.UpcomingAnimeViewModel =
        mihon.feature.upcoming.anime.UpcomingAnimeViewModel(this)

    fun createUpcomingMangaViewModel(): mihon.feature.upcoming.manga.UpcomingMangaViewModel =
        mihon.feature.upcoming.manga.UpcomingMangaViewModel(this)

    val discordRpc: DiscordRpcService = DiscordRpcService(
        scope = scope,
        configProvider = {
            val s = settingsStore.current
            DiscordRpcConfig(
                enabled = s.discordRpcEnabled,
                useChapterTitle = s.discordUseChapterTitle,
                showProgress = s.discordShowProgress,
                showTimestamps = s.discordShowTimestamps,
                customMessage = s.discordCustomMessage,
                incognito = s.incognitoMode || s.discordIncognito,
                activityType = s.discordActivityType,
                buttonLabel = s.discordButtonLabel,
                buttonUrl = s.discordButtonUrl,
                rpcStatus = s.discordRpcStatus,
                showButtons = s.discordShowButtons,
                showDownloadButton = s.discordShowDownloadButton,
                showDiscordButton = s.discordShowDiscordButton,
            )
        },
    )

    val autoBackupScheduler: AutoBackupScheduler = AutoBackupScheduler(
        scope = scope,
        backupsDir = File(paths.rootDir, "backups"),
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
    )

    val updateProgress: StateFlow<LibraryUpdateProgress> get() = libraryUpdater.progress
    val libraryJobProgress: eu.kanade.tachiyomi.data.library.LibraryJobProgress get() = libraryUpdater.jobProgress
    val updatingEntryIds: StateFlow<Set<Long>> get() = libraryUpdater.updatingEntries.ids

    fun startAnimeLibraryUpdate(categoryId: Long? = null, isManual: Boolean = true) {
        eu.kanade.tachiyomi.data.library.AnimeLibraryUpdateJob.startNow(libraryUpdater, categoryId, isManual)
    }

    fun startMangaLibraryUpdate(categoryId: Long? = null, isManual: Boolean = true) {
        eu.kanade.tachiyomi.data.library.MangaLibraryUpdateJob.startNow(libraryUpdater, categoryId, isManual)
    }

    fun stopLibraryUpdate() {
        eu.kanade.tachiyomi.data.library.LibraryJobCanceller.cancel(libraryUpdater)
    }

    fun exportLibraryCsv(
        target: File,
        options: eu.kanade.tachiyomi.data.export.ExportOptions = eu.kanade.tachiyomi.data.export.ExportOptions(),
    ): Int = libraryExporter.exportCsv(target, options)

    fun saveImageToPictures(
        fileName: String,
        source: java.io.InputStream,
        outputDir: File? = null,
    ): File = if (outputDir != null) {
        imageSaver.saveImage(fileName, source, outputDir)
    } else {
        imageSaver.saveImage(fileName, source)
    }

    fun startSourceHttpServer(server: eu.kanade.tachiyomi.animesource.model.HttpServer): Int? =
        httpServerService.start(server)

    fun stopSourceHttpServer() {
        httpServerService.stop()
    }

    val snackbarHostState = SnackbarHostState()

    private val initialRoute: DesktopRoute = when (settingsStore.current.startScreen) {
        "ANIME" -> DesktopRoute.Library(MediaType.ANIME)
        "MANGA" -> DesktopRoute.Library(MediaType.MANGA)
        "UPDATES" -> DesktopRoute.Updates
        "HISTORY" -> DesktopRoute.History
        "BROWSE" -> DesktopRoute.Browse()
        else -> DesktopRoute.Home
    }
    private val backStack = mutableListOf<DesktopRoute>(initialRoute)
    private val _currentRoute = MutableStateFlow<DesktopRoute>(initialRoute)
    val currentRoute: StateFlow<DesktopRoute> = _currentRoute.asStateFlow()
    private val _canPop = MutableStateFlow(false)
    val canPopState: StateFlow<Boolean> = _canPop.asStateFlow()

    @Volatile
    private var lastAutoSyncAtMs: Long = 0L

    private val _videoPicker = MutableStateFlow<ActiveVideoPicker?>(null)
    val videoPicker: StateFlow<ActiveVideoPicker?> = _videoPicker.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _alwaysOnTop = MutableStateFlow(false)
    val alwaysOnTop: StateFlow<Boolean> = _alwaysOnTop.asStateFlow()

    private val _showShortcutsDialog = MutableStateFlow(false)
    val showShortcutsDialog: StateFlow<Boolean> = _showShortcutsDialog.asStateFlow()

    private val _pendingBackupRestore = MutableStateFlow<PendingBackupRestore?>(null)
    val pendingBackupRestore: StateFlow<PendingBackupRestore?> = _pendingBackupRestore.asStateFlow()

    private val _isRestoringBackup = MutableStateFlow(false)
    val isRestoringBackup: StateFlow<Boolean> = _isRestoringBackup.asStateFlow()

    private val _isDraggingFile = MutableStateFlow(false)
    val isDraggingFile: StateFlow<Boolean> = _isDraggingFile.asStateFlow()

    private val _isAppLocked = MutableStateFlow(
        settingsStore.current.appLockEnabled && settingsStore.current.appLockPinHash.isNotBlank(),
    )
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _lastCrash = MutableStateFlow<Throwable?>(null)
    val lastCrash: StateFlow<Throwable?> = _lastCrash.asStateFlow()

    fun reportCrash(throwable: Throwable) {
        _lastCrash.value = throwable
    }

    fun clearCrash() {
        _lastCrash.value = null
    }

    private val _extensionUpdatesCount = MutableStateFlow(0)
    val extensionUpdatesCount: StateFlow<Int> = _extensionUpdatesCount.asStateFlow()

    @Volatile
    private var desktopNotificationSink: ((title: String, message: String) -> Unit)? = null

    private var autoUpdateJob: kotlinx.coroutines.Job? = null

    private val _trendingAnime = MutableStateFlow<List<AniListMediaItem>>(emptyList())
    val trendingAnime: StateFlow<List<AniListMediaItem>> = _trendingAnime.asStateFlow()

    private val _trendingManga = MutableStateFlow<List<AniListMediaItem>>(emptyList())
    val trendingManga: StateFlow<List<AniListMediaItem>> = _trendingManga.asStateFlow()

    private val _trendingMovies = MutableStateFlow<List<TmdbMediaItem>>(emptyList())
    val trendingMovies: StateFlow<List<TmdbMediaItem>> = _trendingMovies.asStateFlow()

    private val _trendingTv = MutableStateFlow<List<TmdbMediaItem>>(emptyList())
    val trendingTv: StateFlow<List<TmdbMediaItem>> = _trendingTv.asStateFlow()

    private val _homeLoading = MutableStateFlow(false)
    val homeLoading: StateFlow<Boolean> = _homeLoading.asStateFlow()

    init {
        LocaleManager.setTimeFormat(settingsStore.current.timeFormat)
        eu.kanade.tachiyomi.data.connections.discord.DiscordRpcManager.attach(discordRpc)
        scope.launch(Dispatchers.IO) {
            if (settingsStore.current.autoClearChapterCache) {
                clearDiskCachesInternal()
            }
            extensionManager.reloadAll()
            refreshExtensionUpdatesCount()
            if (settingsStore.current.syncOnAppStart) {
                triggerConfiguredSyncDebounced()
            }
        }
        scope.launch(Dispatchers.Default) {
            settingsStore.settings.collect { s ->
                LocaleManager.setTimeFormat(s.timeFormat)
            }
        }
        autoBackupScheduler.start { settingsStore.current.autoBackupIntervalHours }
        startAutoLibraryUpdateScheduler()
        observeCompletedDownloads()
        refreshHomeTrends()
    }

    fun triggerConfiguredSyncDebounced() {
        val now = System.currentTimeMillis()
        if (now - lastAutoSyncAtMs < 120_000L) return
        val s = settingsStore.current
        val hasSyncYomi = s.syncYomiUrl.isNotBlank() && s.syncYomiApiKey.isNotBlank()
        val hasGDrive = s.googleDriveToken.isNotBlank()
        if (!hasSyncYomi && !hasGDrive) return
        lastAutoSyncAtMs = now
        if (hasSyncYomi) launchSyncYomiNow()
        if (hasGDrive) launchGoogleDriveSyncNow()
    }

    fun onEpisodeCompleted(entry: MediaEntry, episode: EpisodeItem, allEpisodes: List<EpisodeItem>) {
        val s = settingsStore.current
        if (s.deleteAfterRead && downloadManager.shouldAutoDeleteAfterConsume(entry, isBookmarked = episode.bookmark)) {
            runCatching { downloadManager.deleteEpisodeDownload(entry, episode) }
        }
        val ahead = if (s.downloadAheadEpisodes > 0) {
            s.downloadAheadEpisodes
        } else if (s.autoDownloadWhileWatching) {
            1
        } else {
            0
        }
        if (ahead > 0) {
            val sorted = allEpisodes.sortedBy { it.episodeNumber }
            val currentIdx = sorted.indexOfFirst { it.id == episode.id }
            if (currentIdx >= 0) {
                val upcoming = sorted.drop(currentIdx + 1)
                    .filter { !it.seen && !downloadManager.isEpisodeDownloaded(entry, it) }
                    .filter { s.downloadFillermarkedItems || !it.fillermark }
                    .take(ahead)
                if (upcoming.isNotEmpty()) {
                    downloadManager.enqueueEpisodes(entry, upcoming)
                }
            }
        }
        if (s.syncOnEpisodeSeen) {
            triggerConfiguredSyncDebounced()
        }
    }

    fun onChapterCompleted(entry: MediaEntry, chapter: ChapterItem, allChapters: List<ChapterItem>) {
        val s = settingsStore.current
        if (s.deleteAfterRead && downloadManager.shouldAutoDeleteAfterConsume(entry, isBookmarked = chapter.bookmark)) {
            runCatching { downloadManager.deleteChapterDownload(entry, chapter) }
        }
        val ahead = if (s.downloadAheadChapters > 0) {
            s.downloadAheadChapters
        } else if (s.autoDownloadWhileReading) {
            1
        } else {
            0
        }
        if (ahead > 0) {
            val sorted = allChapters.sortedBy { it.chapterNumber }
            val currentIdx = sorted.indexOfFirst { it.id == chapter.id }
            if (currentIdx >= 0) {
                val upcoming = sorted.drop(currentIdx + 1)
                    .filter { !it.read && !downloadManager.isChapterDownloaded(entry, it) }
                    .take(ahead)
                if (upcoming.isNotEmpty()) {
                    downloadManager.enqueueChapters(entry, upcoming)
                }
            }
        }
        if (s.syncOnChapterRead) {
            triggerConfiguredSyncDebounced()
        }
    }

    private fun observeCompletedDownloads() {
        scope.launch(Dispatchers.Default) {
            val seenCompleted = hashSetOf<String>()
            var initialized = false
            downloadManager.queue.collect { tasks ->
                val completedNow = tasks.filter { it.status == DownloadStatus.COMPLETED }
                if (!initialized) {
                    completedNow.forEach { seenCompleted.add(it.id) }
                    initialized = true
                } else {
                    completedNow.forEach { task ->
                        if (seenCompleted.add(task.id)) {
                            val label = LocaleManager.currentStrings.value
                                .getOrDefault("label_downloaded", "Downloaded")
                            notifyDesktop(task.entryTitle, "${task.itemName} — $label")
                        }
                    }
                }
            }
        }
    }

    fun setDesktopNotificationSink(sink: ((title: String, message: String) -> Unit)?) {
        desktopNotificationSink = sink
    }

    fun notifyDesktop(title: String, message: String) {
        if (!settingsStore.current.desktopNotifications) return
        val safeTitle = if (settingsStore.current.hideNotificationContent) {
            LocaleManager.trOrDefault("desktop_app_title", "Animetail")
        } else {
            title
        }
        val safeMessage = if (settingsStore.current.hideNotificationContent) {
            LocaleManager.trOrDefault("label_notifications", "New notification")
        } else {
            message
        }
        runCatching { desktopNotificationSink?.invoke(safeTitle, safeMessage) }
    }

    fun redactHeadersForLog(headers: Map<String, String>): Map<String, String> {
        if (!settingsStore.current.redactSensitiveHeaders) return headers
        val sensitive = setOf("authorization", "cookie", "set-cookie", "x-api-token", "x-emby-token", "auth")
        return headers.mapValues { (k, v) -> if (k.lowercase() in sensitive) "[REDACTED]" else v }
    }

    fun logVerbose(tag: String, message: String) {
        if (settingsStore.current.verboseLogging) {
            println("[$tag] $message")
        }
    }

    internal fun clearDiskCachesInternal(): Long {
        var freed = 0L
        listOf(paths.imageCacheDir, paths.dexCacheDir, paths.networkCacheDir).forEach { dir ->
            if (dir.exists()) {
                dir.walkTopDown().filter { it.isFile }.forEach { f ->
                    val len = f.length()
                    if (runCatching { f.delete() }.getOrDefault(false)) freed += len
                }
            }
        }
        return freed
    }

    suspend fun clearWebViewData(): Long = withContext(Dispatchers.IO) {
        runCatching { networkHelper.cookieJar.removeAll() }
        var freed = 0L
        if (paths.networkCacheDir.exists()) {
            paths.networkCacheDir.walkTopDown().filter { it.isFile }.forEach { f ->
                val len = f.length()
                if (runCatching { f.delete() }.getOrDefault(false)) freed += len
            }
        }
        freed
    }

    fun resetViewerFlags(): Int {
        val dbRows = sqlDelight.getAllAnimeRows().count { it.viewer != 0L } +
            sqlDelight.getAllMangaRows().count { it.user_reader_flags != 0L }
        sqlDelight.resetAllViewerFlags()
        sqlDelight.triggerRefresh()
        settingsStore.update {
            it.copy(
                perMangaReaderMode = emptyMap(),
                perMangaScaleType = emptyMap(),
                perMangaColorPreset = emptyMap(),
            )
        }
        return dbRows
    }

    suspend fun refreshAllLibraryCovers(): Int = withContext(Dispatchers.IO) {
        var refreshed = 0
        val entries = sqlDelight.getLibraryEntries(null, extrasStore)
        entries.forEach { entry ->
            val updated = runCatching { extensionManager.refreshEntryDetails(entry) }.getOrNull()
            if (updated != null && updated.thumbnailUrl != entry.thumbnailUrl) {
                sqlDelight.upsertEntry(updated)
                sqlDelight.triggerRefresh()
                refreshed++
            }
        }
        refreshed
    }

    suspend fun purgeGoogleDriveSyncData(): Result<Boolean> = gdriveSyncService.purge()

    private fun startAutoLibraryUpdateScheduler() {
        autoUpdateJob?.cancel()
        autoUpdateJob = scope.launch(Dispatchers.IO) {
            while (true) {
                delay(30L * 60L * 1000L)
                val hours = settingsStore.current.libraryUpdateIntervalHours
                if (hours > 0 && !updateProgress.value.isRunning) {
                    val intervalMs = hours.toLong() * 60L * 60L * 1000L
                    val lastCheck = sqlDelight.getLibraryEntries(null, extrasStore)
                        .maxOfOrNull { it.lastUpdatedAt } ?: 0L
                    if (System.currentTimeMillis() - lastCheck >= intervalMs) {
                        libraryUpdater.startGlobalUpdate()
                    }
                }
            }
        }
    }

    suspend fun refreshExtensionUpdatesCount() = withContext(Dispatchers.IO) {
        if (!settingsStore.current.checkExtensionUpdates) {
            _extensionUpdatesCount.value = 0
            return@withContext
        }
        runCatching {
            val installed = extrasStore.getInstalledExtensions()
            if (installed.isEmpty()) {
                _extensionUpdatesCount.value = 0
                return@runCatching
            }
            val repos = sqlDelight.getExtensionRepos(null, extrasStore).filter { it.enabled }
            val updatable = mutableSetOf<Pair<MediaType, String>>()
            val installedByKey = installed.associateBy { it.mediaType to it.pkgName }
            repos.forEach { repo ->
                val remoteList = runCatching { extensionManager.repoService.fetchRepoExtensions(repo) }
                    .getOrDefault(emptyList())
                remoteList.forEach { remote ->
                    val key = repo.mediaType to remote.entry.pkg
                    val local = installedByKey[key]
                    if (local != null && local.versionCode > 0 && remote.entry.code > local.versionCode) {
                        updatable.add(key)
                    }
                }
            }
            _extensionUpdatesCount.value = updatable.size
        }
    }

    fun lockApp() {
        if (settingsStore.current.appLockEnabled && settingsStore.current.appLockPinHash.isNotBlank()) {
            _isAppLocked.value = true
        }
    }

    fun unlockApp(pin: String): Boolean {
        val storedHash = settingsStore.current.appLockPinHash
        if (storedHash.isBlank() || hashPin(pin) == storedHash) {
            _isAppLocked.value = false
            return true
        }
        return false
    }

    fun setAppLockPin(pin: String) {
        settingsStore.update {
            it.copy(
                appExtra = it.appExtra.copy(
                    appLockEnabled = pin.isNotBlank(),
                    appLockPinHash = if (pin.isNotBlank()) hashPin(pin) else "",
                ),
            )
        }
        if (pin.isBlank()) {
            _isAppLocked.value = false
        }
    }

    suspend fun checkAppUpdate(): Result<AppUpdateRelease?> = withContext(Dispatchers.IO) {
        runCatching {
            when (val result = appUpdateChecker.checkForUpdate()) {
                is eu.kanade.tachiyomi.data.updater.AppUpdateResult.NewUpdate -> {
                    val tag = "v${result.version}"
                    AppUpdateRelease(
                        versionTag = tag,
                        title = "Animetail $tag",
                        notes = result.releaseNotes
                            .ifBlank {
                                LocaleManager.trOrDefault("desktop_update_available", "New version available.")
                            },
                        releaseUrl = result.releaseUrl
                            .ifBlank { "https://github.com/Animetailapp/Animetail/releases/latest" },
                    )
                }

                eu.kanade.tachiyomi.data.updater.AppUpdateResult.NoNewUpdate -> null
            }
        }
    }

    companion object {
        const val APP_VERSION = "0.21.2"

        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun isNewerVersion(candidate: String, current: String): Boolean {
            val cParts = candidate.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
            val curParts = current.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(cParts.size, curParts.size)
            for (i in 0 until maxLen) {
                val c = cParts.getOrElse(i) { 0 }
                val cur = curParts.getOrElse(i) { 0 }
                if (c != cur) return c > cur
            }
            return false
        }
    }

    private fun buildCustomClient(): OkHttpClient = runCatching {
        val builder = networkHelper.client.newBuilder()
        builder.addInterceptor(
            FlareSolverrInterceptor(
                configProvider = {
                    val s = settingsStore.current
                    FlareSolverrConfig(
                        enabled = s.enableFlareSolverr,
                        url = s.flareSolverrUrl,
                        timeoutMs = s.flareSolverrTimeoutMs,
                    )
                },
                cookieJar = networkHelper.cookieJar,
                clientProvider = { networkHelper.client },
            ),
        )
        builder.addInterceptor { chain ->
            val customUa = settingsStore.current.customUserAgent.trim()
            val req = chain.request()
            if (customUa.isNotEmpty()) {
                chain.proceed(req.newBuilder().header("User-Agent", customUa).build())
            } else {
                chain.proceed(req)
            }
        }
        val s = settingsStore.current
        val dohOption = s.dohProvider
        if (dohOption != DohProviderOption.NONE || s.dohCustomUrl.isNotBlank()) {
            val providerKey = if (s.dohCustomUrl.isNotBlank()) "CUSTOM" else dohOption.name
            DohHelper.buildDohDns(
                providerName = providerKey,
                bootstrapClient = networkHelper.client,
                customUrl = s.dohCustomUrl,
                customBootstrap = s.dohCustomBootstrap,
            )?.let { dns ->
                builder.dns(dns)
            }
        }
        builder.build()
    }.getOrElse { networkHelper.client }

    fun navigateRoot(route: DesktopRoute) {
        backStack.clear()
        backStack.add(route)
        _currentRoute.value = route
        _canPop.value = false
    }

    fun push(route: DesktopRoute) {
        backStack.add(route)
        _currentRoute.value = route
        _canPop.value = backStack.size > 1
    }

    fun pop(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        _currentRoute.value = backStack.last()
        _canPop.value = backStack.size > 1
        return true
    }

    val canPop: Boolean get() = backStack.size > 1

    fun showMessage(msg: String) {
        scope.launch {
            runCatching { snackbarHostState.showSnackbar(msg) }
        }
    }

    fun openVideoPicker(entry: MediaEntry, episode: EpisodeItem, allEpisodes: List<EpisodeItem>) {
        _videoPicker.value = ActiveVideoPicker(entry, episode, allEpisodes)
    }

    fun openPlayer(entry: MediaEntry, episode: EpisodeItem, allEpisodes: List<EpisodeItem>) {
        if (settingsStore.current.useExternalPlayerByDefault) {
            openVideoPicker(entry, episode, allEpisodes)
        } else {
            push(DesktopRoute.Player(entry, episode, allEpisodes))
        }
    }

    fun openDirectStream(title: String, url: String, headers: Map<String, String> = emptyMap()) {
        val cleanTitle = title.ifBlank {
            LocaleManager.currentStrings.value.getOrDefault("label_player", "Stream")
        }
        val entry = MediaEntry(
            id = -1L,
            mediaType = MediaType.ANIME,
            sourceId = 0L,
            url = url,
            title = cleanTitle,
        )
        val ep = EpisodeItem(
            id = -1L,
            animeId = -1L,
            url = url,
            name = cleanTitle,
        )
        val video = Video(
            videoUrl = url,
            videoTitle = cleanTitle,
            headers = if (headers.isNotEmpty()) headers.toHeaders() else null,
            preferred = true,
        )
        push(DesktopRoute.Player(entry, ep, listOf(ep), directStreamVideo = video))
    }

    fun resolveEntrySourceName(entry: MediaEntry): String =
        extensionManager.getSourceName(entry.mediaType, entry.sourceId)

    fun setFullscreen(fullscreen: Boolean) {
        _isFullscreen.value = fullscreen
    }

    fun setAlwaysOnTop(enabled: Boolean) {
        _alwaysOnTop.value = enabled
    }

    fun toggleAlwaysOnTop(): Boolean {
        val next = !_alwaysOnTop.value
        _alwaysOnTop.value = next
        return next
    }

    fun setShowShortcutsDialog(show: Boolean) {
        _showShortcutsDialog.value = show
    }

    fun toggleShortcutsDialog() {
        _showShortcutsDialog.value = !_showShortcutsDialog.value
    }

    fun setDraggingFile(dragging: Boolean) {
        _isDraggingFile.value = dragging
    }

    fun dismissPendingBackupRestore() {
        if (!_isRestoringBackup.value) {
            _pendingBackupRestore.value = null
        }
    }

    fun handleDroppedFiles(files: List<File>) {
        if (_isAppLocked.value) return
        val strings = LocaleManager.currentStrings.value
        val classified = classifyDroppedFiles(files)
        if (classified.apkFiles.isEmpty() && classified.backupFiles.isEmpty()) {
            if (classified.unsupportedFiles.isNotEmpty()) {
                val apkHint = strings.getOrDefault("desktop_drop_apk_title", "Install extension")
                val backupHint = strings.getOrDefault("desktop_drop_backup_title", "Restore backup")
                showMessage(".apk ($apkHint) • .tachibk ($backupHint)")
            }
            return
        }

        if (classified.apkFiles.isNotEmpty()) {
            scope.launch {
                classified.apkFiles.forEach { apk ->
                    val currentStrings = LocaleManager.currentStrings.value
                    showMessage(
                        currentStrings.getOrDefault(
                            "desktop_drop_apk_message",
                            "Installing APK extension: %s",
                            apk.name,
                        ),
                    )
                    runCatching {
                        extensionManager.installLocalApk(apk, MediaType.ANIME)
                    }.onSuccess { loaded ->
                        if (loaded.error != null) {
                            showMessage("${loaded.name}: ${loaded.error}")
                        } else {
                            val title = currentStrings.getOrDefault("desktop_drop_apk_title", "Install extension")
                            showMessage("$title: ${loaded.name} (${loaded.versionName})")
                        }
                    }.onFailure { err ->
                        showMessage("${apk.name}: ${err.message}")
                    }
                }
            }
        }

        val backupFile = classified.backupFiles.firstOrNull()
        if (backupFile != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { BackupManager.inspectBackup(backupFile) }
                }.onSuccess { preview ->
                    _pendingBackupRestore.value = PendingBackupRestore(backupFile, preview)
                }.onFailure { err ->
                    val prefix = LocaleManager.currentStrings.value
                        .getOrDefault("invalid_backup_file", "Invalid backup file:")
                    showMessage("$prefix ${backupFile.name} (${err.message})")
                }
            }
        }
    }

    fun confirmPendingBackupRestore(options: RestoreOptions = RestoreOptions()) {
        val pending = _pendingBackupRestore.value ?: return
        if (_isRestoringBackup.value) return
        scope.launch {
            _isRestoringBackup.value = true
            runCatching {
                backupNotifier.showRestoreProgress(pending.file.name, 0, 1)
                withContext(Dispatchers.IO) {
                    BackupManager.importBackup(
                        pending.file,
                        sqlDelight,
                        extrasStore,
                        options,
                        settingsStore,
                        paths.extensionPrefsDir,
                    )
                }
            }.onSuccess { summary ->
                backupNotifier.showRestoreComplete(0, null)
                _pendingBackupRestore.value = null
                val strings = LocaleManager.currentStrings.value
                val title = strings.getOrDefault("desktop_drop_backup_title", "Restore backup")
                val animeLbl = strings.getOrDefault("label_anime", "Anime")
                val mangaLbl = strings.getOrDefault("label_manga", "Manga")
                val catLbl = strings.getOrDefault("categories", "Categories")
                val trackLbl = strings.getOrDefault("track", "Tracking")
                showMessage(
                    "$title: ${summary.animeImported} $animeLbl, ${summary.mangaImported} $mangaLbl, " +
                        "${summary.categoriesImported} $catLbl, ${summary.tracksImported} $trackLbl",
                )
            }.onFailure { err ->
                backupNotifier.showRestoreError(err.message)
                val prefix = LocaleManager.currentStrings.value
                    .getOrDefault("invalid_backup_file", "Invalid backup file:")
                showMessage("$prefix ${err.message}")
            }
            _isRestoringBackup.value = false
        }
    }

    fun closeVideoPicker() {
        _videoPicker.value = null
    }

    fun openOrCreateEntry(entry: MediaEntry) {
        val persistedId = sqlDelight.upsertEntry(entry)
        sqlDelight.triggerRefresh()
        val persisted = sqlDelight.getEntryById(persistedId, entry.mediaType, extrasStore)
            ?: entry.copy(id = persistedId)
        push(DesktopRoute.Detail(persisted))
    }

    fun refreshHomeTrends() {
        scope.launch {
            _homeLoading.value = true
            val s = settingsStore.current
            if (s.enableAnilist) {
                runCatching {
                    _trendingAnime.value = aniListService.fetchTrending(MediaType.ANIME, s.itemsPerSection)
                }
                runCatching {
                    _trendingManga.value = aniListService.fetchTrending(MediaType.MANGA, s.itemsPerSection)
                }
            }
            if (s.enableTmdb && s.tmdbApiKey.isNotBlank()) {
                runCatching {
                    _trendingMovies.value = tmdbService.fetchTrendingMovies()
                }
                runCatching {
                    _trendingTv.value = tmdbService.fetchTrendingTv()
                }
            }
            _homeLoading.value = false
        }
    }

    fun launchSyncYomiNow() {
        scope.launch {
            val s = settingsStore.current
            val strings = LocaleManager.currentStrings.value
            if (s.syncYomiUrl.isBlank() || s.syncYomiApiKey.isBlank()) {
                val settingsLbl = strings.getOrDefault("label_settings", "Settings")
                showMessage("SyncYomi: URL / API key ($settingsLbl)")
                return@launch
            }
            showMessage("${strings.getOrDefault("loading", "Loading…")} (SyncYomi)")
            syncNotifier.showStarted(syncYomiService.name)
            val result = eu.kanade.tachiyomi.data.sync.SyncDataJob.run(
                eu.kanade.tachiyomi.data.sync.SyncManager(services = listOf(syncYomiService)),
            )
            result.onSuccess { msg ->
                syncNotifier.showSuccess(msg)
                showMessage(msg)
            }.onFailure { err ->
                val errMsg = err.message ?: "SyncYomi error"
                syncNotifier.showError(errMsg)
                showMessage("SyncYomi: $errMsg")
            }
        }
    }

    fun launchGoogleDriveSyncNow() {
        scope.launch {
            val s = settingsStore.current
            val strings = LocaleManager.currentStrings.value
            if (s.googleDriveToken.isBlank()) {
                val settingsLbl = strings.getOrDefault("label_settings", "Settings")
                showMessage("Google Drive: OAuth token ($settingsLbl)")
                return@launch
            }
            showMessage("${strings.getOrDefault("loading", "Loading…")} (Google Drive)")
            syncNotifier.showStarted(gdriveSyncService.name)
            val result = eu.kanade.tachiyomi.data.sync.SyncDataJob.run(
                eu.kanade.tachiyomi.data.sync.SyncManager(services = listOf(gdriveSyncService)),
            )
            result.onSuccess { msg ->
                if (settingsStore.current.googleDriveEmail.isBlank()) {
                    gdriveSyncService.fetchAccountEmail(s.googleDriveToken).onSuccess { email ->
                        settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveEmail = email)) }
                    }
                }
                syncNotifier.showSuccess(msg)
                showMessage(msg)
            }.onFailure { err ->
                val errMsg = err.message ?: "Google Drive error"
                syncNotifier.showError(errMsg)
                showMessage("Google Drive: $errMsg")
            }
        }
    }

    fun runAutoBackupNow() {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { autoBackupScheduler.runBackupNow() }
            }.onSuccess { file ->
                val backupLbl = LocaleManager.currentStrings.value.getOrDefault("label_backup", "Backup")
                showMessage("$backupLbl: ${file.name}")
            }.onFailure { err ->
                val backupLbl = LocaleManager.currentStrings.value.getOrDefault("label_backup", "Backup")
                showMessage("$backupLbl: ${err.message}")
            }
        }
    }

    fun syncTrackersAfterComplete(entry: MediaEntry, completedNumber: Int, isManualMark: Boolean = false) {
        val s = settingsStore.current
        val enabled = if (isManualMark) s.autoUpdateMangaOnMarkRead else s.autoSyncTrackers
        if (!enabled || completedNumber <= 0) return
        scope.launch(Dispatchers.IO) {
            val tracks = sqlDelight.getTracksByEntryId(entry.mediaType, entry.id)
            tracks.forEach { tr ->
                if (!s.trackingSyncEnhanced &&
                    (
                        tr.trackerId == TrackerIds.KOMGA || tr.trackerId == TrackerIds.KAVITA ||
                            tr.trackerId == TrackerIds.SUWAYOMI ||
                            tr.trackerId == TrackerIds.JELLYFIN
                        )
                ) {
                    return@forEach
                }
                if (s.smartSyncTracker && tr.totalCount > 0 && tr.progress >= tr.totalCount) {
                    return@forEach
                }
                if (completedNumber > tr.progress.toInt()) {
                    val tracker = trackerManager.trackerById(tr.trackerId) ?: return@forEach
                    if (!tracker.isLoggedIn) return@forEach
                    runCatching {
                        val status = if (tr.status > 0L) tr.status else 1L
                        val ok = tracker.syncProgress(
                            mediaType = entry.mediaType,
                            remoteId = tr.remoteId,
                            progress = completedNumber,
                            status = status,
                            score = tr.score,
                        )
                        if (ok) {
                            val updatedTrack = tr.copy(progress = completedNumber.toDouble())
                            if (entry.mediaType == MediaType.ANIME) {
                                sqlDelight.upsertAnimeTrackByEntryId(updatedTrack)
                            } else {
                                sqlDelight.upsertMangaTrackByEntryId(updatedTrack)
                            }
                        }
                    }
                }
            }
        }
    }

    fun createDownloadedTitlesViewModel(): eu.kanade.tachiyomi.ui.download.library.DownloadedTitlesViewModel =
        eu.kanade.tachiyomi.ui.download.library.DownloadedTitlesViewModel(
            downloadManager = downloadManager,
            storageDir = File(paths.rootDir, "downloads"),
            sourceNameResolver = { sid ->
                extensionManager.sources.value.firstOrNull { it.id == sid }?.name ?: sid.toString()
            },
        )

    val animeDownloadManager: eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
        get() = appGraph.resolve()

    val mangaDownloadManager: eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
        get() = appGraph.resolve()

    fun createAnimeDownloadQueueViewModel(): eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel =
        viewModelFactory.create()

    fun createMangaDownloadQueueViewModel(): eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel =
        viewModelFactory.create()

    val backupNotifier: eu.kanade.tachiyomi.data.backup.BackupNotifier
        get() = appGraph.resolve()

    val backupDecoder: eu.kanade.tachiyomi.data.backup.BackupDecoder
        get() = appGraph.resolve()

    val backupFileValidator: eu.kanade.tachiyomi.data.backup.BackupFileValidator
        get() = appGraph.resolve()

    val backupCreator: eu.kanade.tachiyomi.data.backup.create.BackupCreator
        get() = appGraph.resolve()

    val backupCreateJob: eu.kanade.tachiyomi.data.backup.create.BackupCreateJob
        get() = appGraph.resolve()

    val backupRestorer: eu.kanade.tachiyomi.data.backup.restore.BackupRestorer
        get() = appGraph.resolve()

    val backupRestoreJob: eu.kanade.tachiyomi.data.backup.restore.BackupRestoreJob
        get() = appGraph.resolve()

    val syncNotifier: eu.kanade.tachiyomi.data.sync.SyncNotifier
        get() = appGraph.resolve()

    val syncYomiService: eu.kanade.tachiyomi.data.sync.service.SyncYomiSyncService
        get() = appGraph.resolve()

    val gdriveSyncService: eu.kanade.tachiyomi.data.sync.service.GoogleDriveSyncService
        get() = appGraph.resolve()

    val syncManager: eu.kanade.tachiyomi.data.sync.SyncManager
        get() = appGraph.resolve()

    // Flow 9: Trackers & Connections
    val trackerDependencies: eu.kanade.tachiyomi.data.track.TrackerDependencies
        get() = appGraph.resolve()

    val androidTrackerManager: eu.kanade.tachiyomi.data.track.TrackerManager
        get() = appGraph.resolve()

    val connectionsManager: eu.kanade.tachiyomi.data.connections.ConnectionsManager
        get() = appGraph.resolve()

    val discordConnection: eu.kanade.tachiyomi.data.connections.discord.Discord
        get() = appGraph.resolve()

    val trackPreferences: eu.kanade.domain.track.service.TrackPreferences
        get() = appGraph.resolve()

    val connectionsPreferences: eu.kanade.domain.connections.service.ConnectionsPreferences
        get() = appGraph.resolve()

    val addAnimeTracks: eu.kanade.domain.track.anime.interactor.AddAnimeTracks
        get() = appGraph.resolve()

    val addMangaTracks: eu.kanade.domain.track.manga.interactor.AddMangaTracks
        get() = appGraph.resolve()

    val trackEpisode: eu.kanade.domain.track.anime.interactor.TrackEpisode
        get() = appGraph.resolve()

    val trackChapter: eu.kanade.domain.track.manga.interactor.TrackChapter
        get() = appGraph.resolve()

    val refreshAnimeTracks: eu.kanade.domain.track.anime.interactor.RefreshAnimeTracks
        get() = appGraph.resolve()

    val refreshMangaTracks: eu.kanade.domain.track.manga.interactor.RefreshMangaTracks
        get() = appGraph.resolve()

    val syncEpisodeProgressWithTrack: eu.kanade.domain.track.anime.interactor.SyncEpisodeProgressWithTrack
        get() = appGraph.resolve()

    val syncChapterProgressWithTrack: eu.kanade.domain.track.manga.interactor.SyncChapterProgressWithTrack
        get() = appGraph.resolve()

    val delayedAnimeTrackingStore: eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
        get() = appGraph.resolve()

    val delayedMangaTrackingStore: eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
        get() = appGraph.resolve()

    val delayedAnimeTrackingUpdateJob: eu.kanade.domain.track.anime.service.DelayedAnimeTrackingUpdateJob
        get() = appGraph.resolve()

    val delayedMangaTrackingUpdateJob: eu.kanade.domain.track.manga.service.DelayedMangaTrackingUpdateJob
        get() = appGraph.resolve()

    fun createAnimeStorageViewModel(): eu.kanade.tachiyomi.ui.storage.anime.AnimeStorageViewModel =
        viewModelFactory.create()

    fun createMangaStorageViewModel(): eu.kanade.tachiyomi.ui.storage.manga.MangaStorageViewModel =
        viewModelFactory.create()

    fun shutdown() {
        runCatching { autoUpdateJob?.cancel() }
        runCatching { mpvController.stopCurrent() }
        if (malServiceInitialized) {
            runCatching { malService.stopLoopbackListener() }
        }
        runCatching { downloadManager.shutdown() }
        runCatching { eu.kanade.tachiyomi.data.library.LibraryJobCanceller.cancel(libraryUpdater) }
        runCatching { httpServerService.stop() }
        runCatching { autoBackupScheduler.stop() }
        runCatching { discordRpc.disconnect() }
        runCatching { eu.kanade.tachiyomi.data.connections.discord.DiscordRpcManager.attach(null) }
        runCatching { sqlDelight.close() }
        runCatching { extrasStore.close() }
        runCatching { scope.cancel() }
    }
}
