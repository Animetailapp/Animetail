package mihon.app.di

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import aniyomi.core.common.torrent.TorrentPreferences
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.download.DownloadManager
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.HosterCache
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.DlnaCastService
import com.animetail.desktop.player.LanStreamRelay
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.base.ExtensionInstallerPreference
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.domain.download.anime.interactor.DeleteEpisodeDownload
import eu.kanade.domain.download.manga.interactor.DeleteChapterDownload
import eu.kanade.domain.entries.anime.interactor.GetAnimeAudioLanguage
import eu.kanade.domain.entries.anime.interactor.SetAnimeAutoDownload
import eu.kanade.domain.entries.anime.interactor.SetAnimeViewerFlags
import eu.kanade.domain.entries.anime.interactor.SyncRelatedAnimeWithSource
import eu.kanade.domain.entries.anime.interactor.SyncSeasonsWithSource
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.entries.manga.interactor.GetExcludedScanlators
import eu.kanade.domain.entries.manga.interactor.SetExcludedScanlators
import eu.kanade.domain.entries.manga.interactor.SetMangaViewerFlags
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionLanguages
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionSources
import eu.kanade.domain.extension.anime.interactor.GetAnimeExtensionsByType
import eu.kanade.domain.extension.anime.interactor.TrustAnimeExtension
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionLanguages
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionSources
import eu.kanade.domain.extension.manga.interactor.GetMangaExtensionsByType
import eu.kanade.domain.extension.manga.interactor.TrustMangaExtension
import eu.kanade.domain.items.chapter.interactor.GetAvailableScanlators
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.domain.items.chapter.interactor.SyncChaptersWithSource
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import eu.kanade.domain.items.episode.interactor.SyncEpisodesWithSource
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.source.anime.interactor.GetAnimeSourcesWithFavoriteCount
import eu.kanade.domain.source.anime.interactor.GetEnabledAnimeSources
import eu.kanade.domain.source.anime.interactor.GetExhSavedSearch
import eu.kanade.domain.source.anime.interactor.GetLanguagesWithAnimeSources
import eu.kanade.domain.source.anime.interactor.InsertSavedSearch
import eu.kanade.domain.source.anime.interactor.ToggleAnimeIncognito
import eu.kanade.domain.source.anime.interactor.ToggleAnimeSource
import eu.kanade.domain.source.anime.interactor.ToggleAnimeSourcePin
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.domain.source.interactor.ToggleLanguage
import eu.kanade.domain.source.manga.interactor.GetEnabledMangaSources
import eu.kanade.domain.source.manga.interactor.GetLanguagesWithMangaSources
import eu.kanade.domain.source.manga.interactor.GetMangaIncognitoState
import eu.kanade.domain.source.manga.interactor.GetMangaSourcesWithFavoriteCount
import eu.kanade.domain.source.manga.interactor.ToggleExcludeFromMangaDataSaver
import eu.kanade.domain.source.manga.interactor.ToggleMangaIncognito
import eu.kanade.domain.source.manga.interactor.ToggleMangaSource
import eu.kanade.domain.source.manga.interactor.ToggleMangaSourcePin
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.sync.SyncPreferences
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
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresViewModel
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonEntry
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreenModel
import eu.kanade.presentation.more.storage.StorageItem
import eu.kanade.tachiyomi.core.security.PrivacyPreferences
import eu.kanade.tachiyomi.core.security.SecurityPreferences
import eu.kanade.tachiyomi.data.backup.BackupDecoder
import eu.kanade.tachiyomi.data.backup.BackupFileValidator
import eu.kanade.tachiyomi.data.backup.BackupNotifier
import eu.kanade.tachiyomi.data.backup.create.BackupCreateJob
import eu.kanade.tachiyomi.data.backup.create.BackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeCategoriesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.AnimeSourcesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.CustomButtonBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.ExtensionStoresBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.ExtensionsBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaCategoriesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.MangaSourcesBackupCreator
import eu.kanade.tachiyomi.data.backup.create.creators.PreferenceBackupCreator
import eu.kanade.tachiyomi.data.backup.restore.BackupRestoreJob
import eu.kanade.tachiyomi.data.backup.restore.BackupRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.AnimeCategoriesRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.AnimeRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.CustomButtonRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.ExtensionStoreRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.ExtensionsRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.MangaCategoriesRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.MangaRestorer
import eu.kanade.tachiyomi.data.backup.restore.restorers.PreferenceRestorer
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import eu.kanade.tachiyomi.data.connections.ConnectionsManager
import eu.kanade.tachiyomi.data.connections.discord.Discord
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadConditions
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadJob
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadJob
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.library.anime.AnimeMetadataUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.library.manga.MangaMetadataUpdateJob
import eu.kanade.tachiyomi.data.opdetect.EpisodeAudioReader
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.data.sync.SyncManager
import eu.kanade.tachiyomi.data.sync.SyncNotifier
import eu.kanade.tachiyomi.data.sync.service.GoogleDriveSyncService
import eu.kanade.tachiyomi.data.sync.service.SyncYomiSyncService
import eu.kanade.tachiyomi.data.track.TrackerDependencies
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.buildAndroidTrackers
import eu.kanade.tachiyomi.extension.ExtensionUpdateNotifier
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.anime.installer.DesktopInstallerAnime
import eu.kanade.tachiyomi.extension.anime.installer.InstallerAnime
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionInstallService
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionInstaller
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionLoader
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.extension.manga.installer.DesktopInstallerManga
import eu.kanade.tachiyomi.extension.manga.installer.InstallerManga
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionInstallService
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionInstaller
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionLoader
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.source.anime.AndroidAnimeSourceManager
import eu.kanade.tachiyomi.source.manga.AndroidMangaSourceManager
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionFilterViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.HosterCachePreferences
import eu.kanade.tachiyomi.ui.browse.anime.migration.anime.MigrateAnimeViewModel
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.migration.sources.MigrateAnimeSourceViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesFilterViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionFilterViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.migration.manga.MigrateMangaViewModel
import eu.kanade.tachiyomi.ui.browse.manga.migration.search.MigrateMangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.migration.sources.MigrateMangaSourceViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesFilterViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchViewModel
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenModel
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenModel
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySettingsViewModel
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryViewModel
import eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySettingsViewModel
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryViewModel
import eu.kanade.tachiyomi.ui.libraryupdateerror.LibraryUpdateErrorsViewModel
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerObserver
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.PlayerWindowLayoutObserver
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastServerRetry
import eu.kanade.tachiyomi.ui.player.cast.HlsFormatProbe
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPlayback
import eu.kanade.tachiyomi.ui.player.loader.HosterCacheStore
import eu.kanade.tachiyomi.ui.player.loader.HosterStateWriter
import eu.kanade.tachiyomi.ui.player.loader.LastPlayedVideoStore
import eu.kanade.tachiyomi.ui.player.loader.RememberedTracksStore
import eu.kanade.tachiyomi.ui.player.loader.SourceServerNames
import eu.kanade.tachiyomi.ui.player.settings.AdvancedPlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences
import eu.kanade.tachiyomi.ui.player.settings.DecoderPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.player.utils.AniSkipApi
import eu.kanade.tachiyomi.ui.player.utils.TrackSelect
import eu.kanade.tachiyomi.ui.reader.SaveImageNotifier
import eu.kanade.tachiyomi.ui.reader.loader.ChapterLoader
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.stats.anime.AnimeStatsViewModel
import eu.kanade.tachiyomi.ui.stats.manga.MangaStatsViewModel
import eu.kanade.tachiyomi.ui.storage.anime.AnimeStorageViewModel
import eu.kanade.tachiyomi.ui.storage.manga.MangaStorageViewModel
import eu.kanade.tachiyomi.ui.updates.UpdatesSettingsViewModel
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesViewModel
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import mihon.app.di.injekt.MetroInjektRegistrar
import mihon.core.migration.Migration
import mihon.core.migration.Migrator
import mihon.core.migration.migrations.AddAllLangMigration
import mihon.core.migration.migrations.CategoryPreferencesCleanupMigration
import mihon.core.migration.migrations.CombineUpdateRestrictionMigration
import mihon.core.migration.migrations.ContentWarningMigration
import mihon.core.migration.migrations.CoverToExternalFileMigration
import mihon.core.migration.migrations.DOHMigration
import mihon.core.migration.migrations.DeleteExternalChapterCacheDirMigration
import mihon.core.migration.migrations.DontRunJobsMigration
import mihon.core.migration.migrations.EnableAutoBackupMigration
import mihon.core.migration.migrations.EnumsMigration
import mihon.core.migration.migrations.ExternalRepoMigration
import mihon.core.migration.migrations.ForceMALLogOutMigration
import mihon.core.migration.migrations.ForceSubtitleAssOverrideMigration
import mihon.core.migration.migrations.HorizontalSwipeGestureMigration
import mihon.core.migration.migrations.InstallationIdMigration
import mihon.core.migration.migrations.InternalChapterCacheDirMigration
import mihon.core.migration.migrations.LogOutMALMigration
import mihon.core.migration.migrations.LogOutSimklAuthV1Migration
import mihon.core.migration.migrations.MergeSortTypeDirectionMigration
import mihon.core.migration.migrations.MigrateRotationViewerValuesMigration
import mihon.core.migration.migrations.MigrateSecureScreenMigration
import mihon.core.migration.migrations.MigrateSortingModeMigration
import mihon.core.migration.migrations.MigrateToTriStateMigration
import mihon.core.migration.migrations.MigrateTriStateMigration
import mihon.core.migration.migrations.MoveChapterPreferencesMigration
import mihon.core.migration.migrations.MovePlayerPreferencesMigration
import mihon.core.migration.migrations.NavigationOptionsMigration
import mihon.core.migration.migrations.NoAppStateMigration
import mihon.core.migration.migrations.PermaTrustExtensionsMigration
import mihon.core.migration.migrations.PlayerPreferenceMigration
import mihon.core.migration.migrations.PrefLangMigration
import mihon.core.migration.migrations.PrivatePreferenceMigration
import mihon.core.migration.migrations.RelativeTimestampMigration
import mihon.core.migration.migrations.RemoveBackgroundJobsMigration
import mihon.core.migration.migrations.RemoveOneTwoHourUpdateMigration
import mihon.core.migration.migrations.RemoveQuickUpdateMigration
import mihon.core.migration.migrations.RemoveReaderTapMigration
import mihon.core.migration.migrations.RenameEnumMigration
import mihon.core.migration.migrations.ResetRotationMigration
import mihon.core.migration.migrations.ResetSortPreferenceRemovedMigration
import mihon.core.migration.migrations.SetupAnimeLibraryUpdateMigration
import mihon.core.migration.migrations.SetupBackgroundTasksMigration
import mihon.core.migration.migrations.SetupBackupCreateMigration
import mihon.core.migration.migrations.SetupMangaLibraryUpdateMigration
import mihon.core.migration.migrations.SplitPreferencesMigration
import mihon.core.migration.migrations.SubtitleAssEnumMigration
import mihon.core.migration.migrations.TrustExtensionRepositoryMigration
import mihon.core.migration.migrations.VerticalNavigatorMigration
import mihon.core.migration.migrations.VideoOrientationMigration
import mihon.core.migration.migrations.VideoPlayerPreferenceMigration
import mihon.data.cache.ChapterCache
import mihon.data.database.DatabaseRepositoryImpl
import mihon.data.extension.repository.AnimeExtensionStoreRepositoryImpl
import mihon.data.extension.repository.MangaExtensionStoreRepositoryImpl
import mihon.data.extension.service.AnimeExtensionStoreService
import mihon.data.extension.service.MangaExtensionStoreService
import mihon.domain.database.repository.DatabaseRepository
import mihon.domain.extension.anime.interactor.AddAnimeExtensionStore
import mihon.domain.extension.anime.interactor.GetAnimeExtensionStoreCountAsFlow
import mihon.domain.extension.anime.interactor.GetAnimeExtensionStores
import mihon.domain.extension.anime.interactor.RemoveAnimeExtensionStore
import mihon.domain.extension.anime.interactor.UpdateAnimeExtensionStores
import mihon.domain.extension.anime.repository.AnimeExtensionStoreRepository
import mihon.domain.extension.manga.interactor.AddMangaExtensionStore
import mihon.domain.extension.manga.interactor.GetMangaExtensionStoreCountAsFlow
import mihon.domain.extension.manga.interactor.GetMangaExtensionStores
import mihon.domain.extension.manga.interactor.RemoveMangaExtensionStore
import mihon.domain.extension.manga.interactor.UpdateMangaExtensionStores
import mihon.domain.extension.manga.repository.MangaExtensionStoreRepository
import mihon.domain.items.chapter.interactor.FilterChaptersForDownload
import mihon.domain.items.episode.interactor.FilterEpisodesForDownload
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import mihon.domain.upcoming.anime.interactor.GetUpcomingAnime
import mihon.domain.upcoming.manga.interactor.GetUpcomingManga
import okhttp3.OkHttpClient
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.storage.AndroidStorageFolderProvider
import tachiyomi.core.common.storage.FolderProvider
import tachiyomi.core.common.storage.UniFileTempFileManager
import tachiyomi.data.DatabaseBindings
import tachiyomi.data.backup.RestoreRepositoryImpl
import tachiyomi.data.category.anime.AnimeCategoryRepositoryImpl
import tachiyomi.data.category.manga.MangaCategoryRepositoryImpl
import tachiyomi.data.custombutton.CustomButtonRepositoryImpl
import tachiyomi.data.entries.anime.AnimeRelationRepositoryImpl
import tachiyomi.data.entries.anime.AnimeRepositoryImpl
import tachiyomi.data.entries.anime.CustomAnimeRepositoryImpl
import tachiyomi.data.entries.manga.CustomMangaRepositoryImpl
import tachiyomi.data.entries.manga.MangaRepositoryImpl
import tachiyomi.data.handlers.anime.AndroidAnimeDatabaseHandler
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.AndroidMangaDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler
import tachiyomi.data.history.anime.AnimeHistoryRepositoryImpl
import tachiyomi.data.history.manga.MangaHistoryRepositoryImpl
import tachiyomi.data.items.chapter.ChapterRepositoryImpl
import tachiyomi.data.items.episode.EpisodeRepositoryImpl
import tachiyomi.data.items.episode.segment.EpisodeSegmentRepositoryImpl
import tachiyomi.data.release.ReleaseServiceImpl
import tachiyomi.data.source.anime.AnimeSourceRepositoryImpl
import tachiyomi.data.source.anime.AnimeStubSourceRepositoryImpl
import tachiyomi.data.source.anime.FeedSavedSearchRepositoryImpl
import tachiyomi.data.source.anime.SavedSearchRepositoryImpl
import tachiyomi.data.source.manga.MangaSourceRepositoryImpl
import tachiyomi.data.source.manga.MangaStubSourceRepositoryImpl
import tachiyomi.data.track.anime.AnimeTrackRepositoryImpl
import tachiyomi.data.track.manga.MangaTrackRepositoryImpl
import tachiyomi.data.updates.anime.AnimeUpdatesRepositoryImpl
import tachiyomi.data.updates.manga.MangaUpdatesRepositoryImpl
import tachiyomi.domain.backup.repository.RestoreRepository
import tachiyomi.domain.backup.service.BackupPreferences
import tachiyomi.domain.category.anime.interactor.CreateAnimeCategoryWithName
import tachiyomi.domain.category.anime.interactor.DeleteAnimeCategory
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.anime.interactor.GetVisibleAnimeCategories
import tachiyomi.domain.category.anime.interactor.HideAnimeCategory
import tachiyomi.domain.category.anime.interactor.RenameAnimeCategory
import tachiyomi.domain.category.anime.interactor.ReorderAnimeCategory
import tachiyomi.domain.category.anime.interactor.ResetAnimeCategoryFlags
import tachiyomi.domain.category.anime.interactor.SetAnimeCategories
import tachiyomi.domain.category.anime.interactor.SetAnimeDisplayMode
import tachiyomi.domain.category.anime.interactor.SetSortModeForAnimeCategory
import tachiyomi.domain.category.anime.interactor.ToggleSecretAnimeCategory
import tachiyomi.domain.category.anime.repository.AnimeCategoryRepository
import tachiyomi.domain.category.manga.interactor.CreateMangaCategoryWithName
import tachiyomi.domain.category.manga.interactor.DeleteMangaCategory
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.manga.interactor.GetVisibleMangaCategories
import tachiyomi.domain.category.manga.interactor.HideMangaCategory
import tachiyomi.domain.category.manga.interactor.RenameMangaCategory
import tachiyomi.domain.category.manga.interactor.ReorderMangaCategory
import tachiyomi.domain.category.manga.interactor.ResetMangaCategoryFlags
import tachiyomi.domain.category.manga.interactor.SetMangaCategories
import tachiyomi.domain.category.manga.interactor.SetMangaDisplayMode
import tachiyomi.domain.category.manga.interactor.SetSortModeForMangaCategory
import tachiyomi.domain.category.manga.interactor.ToggleSecretMangaCategory
import tachiyomi.domain.category.manga.repository.MangaCategoryRepository
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.custombuttons.interactor.CreateCustomButton
import tachiyomi.domain.custombuttons.interactor.DeleteCustomButton
import tachiyomi.domain.custombuttons.interactor.GetCustomButtons
import tachiyomi.domain.custombuttons.interactor.ReorderCustomButton
import tachiyomi.domain.custombuttons.interactor.ToggleFavoriteCustomButton
import tachiyomi.domain.custombuttons.interactor.UpdateCustomButton
import tachiyomi.domain.custombuttons.repository.CustomButtonRepository
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.AnimeFetchInterval
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetAnimeByUrlAndSourceId
import tachiyomi.domain.entries.anime.interactor.GetAnimeFavorites
import tachiyomi.domain.entries.anime.interactor.GetAnimeWithEpisodesAndSeasons
import tachiyomi.domain.entries.anime.interactor.GetCustomAnimeInfo
import tachiyomi.domain.entries.anime.interactor.GetDuplicateLibraryAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.interactor.GetRelatedAnime
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.interactor.ResetAnimeViewerFlags
import tachiyomi.domain.entries.anime.interactor.SetAnimeEpisodeFlags
import tachiyomi.domain.entries.anime.interactor.SetAnimeSeasonFlags
import tachiyomi.domain.entries.anime.interactor.SetCustomAnimeInfo
import tachiyomi.domain.entries.anime.interactor.UpdateAnimeNotes
import tachiyomi.domain.entries.anime.repository.AnimeRelationRepository
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.entries.anime.repository.CustomAnimeRepository
import tachiyomi.domain.entries.manga.interactor.GetCustomMangaInfo
import tachiyomi.domain.entries.manga.interactor.GetDuplicateLibraryManga
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.GetMangaByUrlAndSourceId
import tachiyomi.domain.entries.manga.interactor.GetMangaFavorites
import tachiyomi.domain.entries.manga.interactor.GetMangaWithChapters
import tachiyomi.domain.entries.manga.interactor.MangaFetchInterval
import tachiyomi.domain.entries.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.entries.manga.interactor.ResetMangaViewerFlags
import tachiyomi.domain.entries.manga.interactor.SetCustomMangaInfo
import tachiyomi.domain.entries.manga.interactor.SetMangaChapterFlags
import tachiyomi.domain.entries.manga.interactor.UpdateMangaNotes
import tachiyomi.domain.entries.manga.repository.CustomMangaRepository
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.interactor.RemoveAnimeHistory
import tachiyomi.domain.history.anime.interactor.UpsertAnimeHistory
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import tachiyomi.domain.history.manga.interactor.GetMangaHistory
import tachiyomi.domain.history.manga.interactor.GetNextChapters
import tachiyomi.domain.history.manga.interactor.GetTotalReadDuration
import tachiyomi.domain.history.manga.interactor.RemoveMangaHistory
import tachiyomi.domain.history.manga.interactor.UpsertMangaHistory
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import tachiyomi.domain.items.chapter.interactor.GetBookmarkedChaptersByMangaId
import tachiyomi.domain.items.chapter.interactor.GetChapter
import tachiyomi.domain.items.chapter.interactor.GetChapterByUrlAndMangaId
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.interactor.SetMangaDefaultChapterFlags
import tachiyomi.domain.items.chapter.interactor.ShouldUpdateDbChapter
import tachiyomi.domain.items.chapter.interactor.UpdateChapter
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.interactor.GetEpisodeByUrlAndAnimeId
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.interactor.SetAnimeDefaultEpisodeFlags
import tachiyomi.domain.items.episode.interactor.ShouldUpdateDbEpisode
import tachiyomi.domain.items.episode.interactor.UpdateEpisode
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.items.episode.segment.interactor.GetEpisodeSegments
import tachiyomi.domain.items.episode.segment.interactor.SetEpisodeSegments
import tachiyomi.domain.items.episode.segment.repository.EpisodeSegmentRepository
import tachiyomi.domain.items.season.interactor.GetAnimeSeasonsByParentId
import tachiyomi.domain.items.season.interactor.SetAnimeDefaultSeasonFlags
import tachiyomi.domain.items.season.interactor.ShouldUpdateDbSeason
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.release.service.ReleaseService
import tachiyomi.domain.source.anime.interactor.CountFeedSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.CountFeedSavedSearchGlobal
import tachiyomi.domain.source.anime.interactor.DeleteFeedSavedSearchById
import tachiyomi.domain.source.anime.interactor.DeleteSavedSearchById
import tachiyomi.domain.source.anime.interactor.GetAnimeSourcesWithNonLibraryAnime
import tachiyomi.domain.source.anime.interactor.GetFeedSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.GetFeedSavedSearchGlobal
import tachiyomi.domain.source.anime.interactor.GetRemoteAnime
import tachiyomi.domain.source.anime.interactor.GetSavedSearchById
import tachiyomi.domain.source.anime.interactor.GetSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.GetSavedSearchBySourceIdFeed
import tachiyomi.domain.source.anime.interactor.GetSavedSearchGlobalFeed
import tachiyomi.domain.source.anime.interactor.InsertFeedSavedSearch
import tachiyomi.domain.source.anime.interactor.ReorderFeed
import tachiyomi.domain.source.anime.repository.AnimeSourceRepository
import tachiyomi.domain.source.anime.repository.AnimeStubSourceRepository
import tachiyomi.domain.source.anime.repository.FeedSavedSearchRepository
import tachiyomi.domain.source.anime.repository.SavedSearchRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.interactor.GetMangaSourcesWithNonLibraryManga
import tachiyomi.domain.source.manga.interactor.GetRemoteManga
import tachiyomi.domain.source.manga.repository.MangaSourceRepository
import tachiyomi.domain.source.manga.repository.MangaStubSourceRepository
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.domain.storage.service.StoragePreferences
import tachiyomi.domain.track.anime.interactor.DeleteAnimeTrack
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.interactor.GetTracksPerAnime
import tachiyomi.domain.track.anime.interactor.UpsertAnimeTrack
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository
import tachiyomi.domain.track.manga.interactor.DeleteMangaTrack
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.interactor.GetTracksPerManga
import tachiyomi.domain.track.manga.interactor.UpsertMangaTrack
import tachiyomi.domain.track.manga.repository.MangaTrackRepository
import tachiyomi.domain.upcoming.service.UpcomingPreferences
import tachiyomi.domain.updates.anime.interactor.GetAnimeUpdates
import tachiyomi.domain.updates.anime.repository.AnimeUpdatesRepository
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import tachiyomi.domain.updates.manga.repository.MangaUpdatesRepository
import tachiyomi.domain.updates.service.UpdatesPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.io.File

/**
 * Registers the complete Animetail desktop foundation graph into Injekt:
 * Preferences, Storage, Database Handlers, Repositories, Services, and Domain Interactors.
 */
object AppBindings {
    inline fun <reified T : Any> get(): T = Injekt.get()

    fun registerAll(
        paths: AppPaths,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore,
        settingsStore: SettingsStore,
        extensionManager: ExtensionManager,
        networkHelper: NetworkHelper,
        json: Json,
        scope: CoroutineScope,
        downloadManager: DownloadManager? = null,
    ) {
        MetroInjektRegistrar.resetTracking()

        // 1. Core / Platform
        val app = Application(paths.rootDir)
        val context: Context = app
        val preferenceStore: PreferenceStore = AndroidPreferenceStore(context, "animetail_prefs")
        val animeSourceManager = AndroidAnimeSourceManager(extensionManager)
        val mangaSourceManager = AndroidMangaSourceManager(extensionManager)
        val extensionUpdateNotifier = ExtensionUpdateNotifier()
        val animeExtensionLoader = AnimeExtensionLoader(paths.dexCacheDir)
        val mangaExtensionLoader = MangaExtensionLoader(paths.dexCacheDir)
        val animeExtensionInstaller = AnimeExtensionInstaller(extensionManager)
        val mangaExtensionInstaller = MangaExtensionInstaller(extensionManager)
        val animeInstaller = DesktopInstallerAnime(extensionManager)
        val mangaInstaller = DesktopInstallerManga(extensionManager)
        val animeInstallService = AnimeExtensionInstallService(extensionManager)
        val mangaInstallService = MangaExtensionInstallService(extensionManager)
        val animeExtensionManager = AnimeExtensionManager(extensionManager, extensionUpdateNotifier)
        val mangaExtensionManager = MangaExtensionManager(extensionManager, extensionUpdateNotifier)
        val downloadsRoot = File(paths.rootDir, "downloads").apply { mkdirs() }
        var animeConditionsProvider: () -> AnimeDownloadConditions? = { null }
        val animeDownloadManager = AnimeDownloadManager(
            rootDir = downloadsRoot,
            conditionsProvider = { animeConditionsProvider() },
        )
        val mangaDownloadManager = MangaDownloadManager(downloadsRoot)
        val animeDownloadJob = AnimeDownloadJob(animeDownloadManager.downloader, scope)
        val mangaDownloadJob = MangaDownloadJob(mangaDownloadManager.downloader, scope)
        val animeCoverCache = AnimeCoverCache(File(paths.rootDir, "cache/images/anime_covers"))
        val mangaCoverCache = MangaCoverCache(File(paths.rootDir, "cache/images/manga_covers"))
        val animeBackgroundCache = AnimeBackgroundCache(File(paths.rootDir, "cache/images/backgrounds"))
        val hosterCache = HosterCache(File(paths.rootDir, "cache/hosters"))
        val aniListService = AniListService(networkHelper.client)
        val malService = MyAnimeListService(networkHelper.client)
        val unifiedTrackerManager =
            UnifiedTrackerManager(networkHelper.client, settingsStore, aniListService, malService)
        val trackerDependencies = TrackerDependencies(networkHelper.client, json, settingsStore)
        val trackerManager = TrackerManager(buildAndroidTrackers(trackerDependencies, unifiedTrackerManager))
        val filterSerializer = FilterSerializer()
        val torrentServerApi = TorrentServerApi(networkHelper, json)

        MetroInjektRegistrar.registerSingleton<Application>(app, "core")
        MetroInjektRegistrar.registerSingleton<Context>(context, "core")
        MetroInjektRegistrar.registerSingleton<AppPaths>(paths, "core")
        MetroInjektRegistrar.registerSingleton<SettingsStore>(settingsStore, "core")
        MetroInjektRegistrar.registerSingleton<ExtensionManager>(extensionManager, "core")
        MetroInjektRegistrar.registerSingleton<Json>(json, "core")
        MetroInjektRegistrar.registerSingleton<NetworkHelper>(networkHelper, "core")
        MetroInjektRegistrar.registerSingleton<OkHttpClient>(networkHelper.client, "core")
        MetroInjektRegistrar.registerSingleton<CoroutineScope>(scope, "core")
        MetroInjektRegistrar.registerBinding<PreferenceStore, AndroidPreferenceStore>(
            preferenceStore as AndroidPreferenceStore,
            "core",
        )
        MetroInjektRegistrar.registerBinding<AnimeSourceManager, AndroidAnimeSourceManager>(animeSourceManager, "core")
        MetroInjektRegistrar.registerBinding<MangaSourceManager, AndroidMangaSourceManager>(mangaSourceManager, "core")
        MetroInjektRegistrar.registerSingleton(extensionUpdateNotifier, "core")
        MetroInjektRegistrar.registerSingleton(animeExtensionLoader, "core")
        MetroInjektRegistrar.registerSingleton(mangaExtensionLoader, "core")
        MetroInjektRegistrar.registerSingleton(animeExtensionInstaller, "core")
        MetroInjektRegistrar.registerSingleton(mangaExtensionInstaller, "core")
        MetroInjektRegistrar.registerBinding<InstallerAnime, DesktopInstallerAnime>(animeInstaller, "core")
        MetroInjektRegistrar.registerBinding<InstallerManga, DesktopInstallerManga>(mangaInstaller, "core")
        MetroInjektRegistrar.registerSingleton(animeInstallService, "core")
        MetroInjektRegistrar.registerSingleton(mangaInstallService, "core")
        MetroInjektRegistrar.registerSingleton(animeExtensionManager, "core")
        MetroInjektRegistrar.registerSingleton(mangaExtensionManager, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadJob, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.provider, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.cache, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.store, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.pendingDeleter, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.issueLog, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.notifier, "core")
        MetroInjektRegistrar.registerSingleton(animeDownloadManager.downloader, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadJob, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.provider, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.cache, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.store, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.pendingDeleter, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.notifier, "core")
        MetroInjektRegistrar.registerSingleton(mangaDownloadManager.downloader, "core")
        MetroInjektRegistrar.registerSingleton(animeCoverCache, "core")
        MetroInjektRegistrar.registerSingleton(mangaCoverCache, "core")
        MetroInjektRegistrar.registerSingleton(animeBackgroundCache, "core")
        MetroInjektRegistrar.registerSingleton(hosterCache, "core")
        MetroInjektRegistrar.registerSingleton(aniListService, "core")
        MetroInjektRegistrar.registerSingleton(malService, "core")
        MetroInjektRegistrar.registerSingleton(unifiedTrackerManager, "core")
        MetroInjektRegistrar.registerSingleton(trackerDependencies, "core")
        MetroInjektRegistrar.registerSingleton(trackerManager, "core")
        MetroInjektRegistrar.registerSingleton(filterSerializer, "core")
        MetroInjektRegistrar.registerSingleton(torrentServerApi, "core")

        // 2. Storage (must precede StoragePreferences & StorageManager)
        val folderProvider = AndroidStorageFolderProvider(context)
        val tempFileManager = UniFileTempFileManager(context)
        val storagePreferences = StoragePreferences(folderProvider, preferenceStore)
        val storageManager = StorageManager(context, scope, storagePreferences, folderProvider)

        MetroInjektRegistrar.registerBinding<FolderProvider, AndroidStorageFolderProvider>(folderProvider, "storage")
        MetroInjektRegistrar.registerSingleton(tempFileManager, "storage")
        MetroInjektRegistrar.registerSingleton(storageManager, "storage")

        // 3. Preferences (26 classes)
        val torrentPreferences = TorrentPreferences(preferenceStore)
        val basePreferences = BasePreferences(context, preferenceStore)
        val extensionInstallerPreference = basePreferences.extensionInstaller
        val connectionsPreferences = ConnectionsPreferences(preferenceStore)
        val sourcePreferences = SourcePreferences(preferenceStore)
        val syncPreferences = SyncPreferences(preferenceStore)
        val trackPreferences = TrackPreferences(preferenceStore)
        val uiPreferences = UiPreferences(preferenceStore)
        val privacyPreferences = PrivacyPreferences(preferenceStore)
        val securityPreferences = SecurityPreferences(preferenceStore)
        val networkPreferences = NetworkPreferences(preferenceStore, verboseLoggingDefault = false)
        val hosterCachePreferences = HosterCachePreferences(hosterCache)
        val advancedPlayerPreferences = AdvancedPlayerPreferences(preferenceStore)
        val audioPreferences = AudioPreferences(preferenceStore)
        val castSubtitlePreferences = CastSubtitlePreferences(preferenceStore)
        val decoderPreferences = DecoderPreferences(preferenceStore)
        val gesturePreferences = GesturePreferences(preferenceStore)
        val playerPreferences = PlayerPreferences(preferenceStore)
        val subtitlePreferences = SubtitlePreferences(preferenceStore)
        val readerPreferences = ReaderPreferences { settingsStore.current }
        val backupPreferences = BackupPreferences(preferenceStore)
        val downloadPreferences = DownloadPreferences(preferenceStore)
        val libraryPreferences = LibraryPreferences(preferenceStore)
        val upcomingPreferences = UpcomingPreferences(preferenceStore)
        val updatesPreferences = UpdatesPreferences(preferenceStore)

        MetroInjektRegistrar.registerSingleton(torrentPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(TorrentServerUtils(torrentPreferences, torrentServerApi), "core")
        MetroInjektRegistrar.registerSingleton(basePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(extensionInstallerPreference, "pref")
        MetroInjektRegistrar.registerSingleton(connectionsPreferences, "pref")
        val connectionsManager = ConnectionsManager(connectionsPreferences, networkHelper, json)
        MetroInjektRegistrar.registerSingleton(connectionsManager, "core")
        MetroInjektRegistrar.registerSingleton<Discord>(connectionsManager.discord, "core")
        MetroInjektRegistrar.registerSingleton(sourcePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(syncPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(trackPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(uiPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(privacyPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(securityPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(networkPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(hosterCachePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(advancedPlayerPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(audioPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(castSubtitlePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(decoderPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(gesturePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(playerPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(subtitlePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(readerPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(backupPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(downloadPreferences, "pref")
        animeConditionsProvider = {
            AnimeDownloadConditions(
                onlyOnWifi = downloadPreferences.downloadOnlyOverWifi.get(),
                autoDownloadRestrictions = downloadPreferences.autoDownloadDeviceRestrictions.get(),
            )
        }
        MetroInjektRegistrar.registerSingleton(
            AnimeDownloadConditions(
                onlyOnWifi = downloadPreferences.downloadOnlyOverWifi.get(),
                autoDownloadRestrictions = downloadPreferences.autoDownloadDeviceRestrictions.get(),
            ),
            "core",
        )
        MetroInjektRegistrar.registerSingleton(libraryPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(storagePreferences, "pref")
        MetroInjektRegistrar.registerSingleton(upcomingPreferences, "pref")
        MetroInjektRegistrar.registerSingleton(updatesPreferences, "pref")

        // 4. Database Handlers, Repositories & Services
        val databaseBindings = DatabaseBindings(sqlDelight, extrasStore)
        val animeDatabaseHandler = AndroidAnimeDatabaseHandler(sqlDelight, extrasStore)
        val mangaDatabaseHandler = AndroidMangaDatabaseHandler(sqlDelight, extrasStore)
        val databaseRepository = DatabaseRepositoryImpl(sqlDelight)
        val chapterCache = ChapterCache(File(paths.rootDir, "cache/chapters"))
        val animeExtStoreService = AnimeExtensionStoreService(networkHelper.client)
        val mangaExtStoreService = MangaExtensionStoreService(networkHelper.client)
        val animeExtStoreRepo = AnimeExtensionStoreRepositoryImpl(sqlDelight, animeExtStoreService)
        val mangaExtStoreRepo = MangaExtensionStoreRepositoryImpl(sqlDelight, mangaExtStoreService)
        val restoreRepo = RestoreRepositoryImpl(sqlDelight, extrasStore)
        val animeCategoryRepo = AnimeCategoryRepositoryImpl(sqlDelight, extrasStore)
        val mangaCategoryRepo = MangaCategoryRepositoryImpl(sqlDelight, extrasStore)
        val customButtonRepo = CustomButtonRepositoryImpl(sqlDelight)
        val animeRelationRepo = AnimeRelationRepositoryImpl(sqlDelight, extrasStore)
        val animeRepo = AnimeRepositoryImpl(sqlDelight, extrasStore)
        val customAnimeRepo = CustomAnimeRepositoryImpl(context)
        val customMangaRepo = CustomMangaRepositoryImpl(context)
        val mangaRepo = MangaRepositoryImpl(sqlDelight, extrasStore)
        val animeHistoryRepo = AnimeHistoryRepositoryImpl(sqlDelight, extrasStore)
        val mangaHistoryRepo = MangaHistoryRepositoryImpl(sqlDelight, extrasStore)
        val chapterRepo = ChapterRepositoryImpl(sqlDelight, extrasStore)
        val episodeRepo = EpisodeRepositoryImpl(sqlDelight, extrasStore)
        val episodeSegmentRepo = EpisodeSegmentRepositoryImpl()
        val releaseService = ReleaseServiceImpl(networkHelper, json)
        val animeSourceRepo = AnimeSourceRepositoryImpl(animeSourceManager, sqlDelight, extrasStore)
        val animeStubSourceRepo = AnimeStubSourceRepositoryImpl()
        val feedSavedSearchRepo = FeedSavedSearchRepositoryImpl(extrasStore)
        val savedSearchRepo = SavedSearchRepositoryImpl(extrasStore)
        val mangaSourceRepo = MangaSourceRepositoryImpl(mangaSourceManager, sqlDelight, extrasStore)
        val mangaStubSourceRepo = MangaStubSourceRepositoryImpl()
        val animeTrackRepo = AnimeTrackRepositoryImpl(sqlDelight, extrasStore)
        val mangaTrackRepo = MangaTrackRepositoryImpl(sqlDelight, extrasStore)
        val animeUpdatesRepo = AnimeUpdatesRepositoryImpl(sqlDelight, extrasStore)
        val mangaUpdatesRepo = MangaUpdatesRepositoryImpl(sqlDelight, extrasStore)

        MetroInjektRegistrar.registerSingleton(databaseBindings, "repo")
        MetroInjektRegistrar.registerSingleton(sqlDelight, "repo")
        MetroInjektRegistrar.registerSingleton(extrasStore, "repo")
        MetroInjektRegistrar.registerSingleton<tachiyomi.data.Database>(sqlDelight.mangaDatabase, "repo")
        MetroInjektRegistrar.registerSingleton<tachiyomi.mi.data.AnimeDatabase>(sqlDelight.animeDatabase, "repo")
        MetroInjektRegistrar.registerSingleton<app.cash.sqldelight.db.SqlDriver>(sqlDelight.mangaDriver, "repo")
        MetroInjektRegistrar.registerBinding<AnimeDatabaseHandler, AndroidAnimeDatabaseHandler>(
            animeDatabaseHandler,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<MangaDatabaseHandler, AndroidMangaDatabaseHandler>(
            mangaDatabaseHandler,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<DatabaseRepository, DatabaseRepositoryImpl>(databaseRepository, "repo")
        MetroInjektRegistrar.registerSingleton(chapterCache, "repo")
        MetroInjektRegistrar.registerSingleton(animeExtStoreService, "repo")
        MetroInjektRegistrar.registerSingleton(mangaExtStoreService, "repo")
        MetroInjektRegistrar.registerBinding<AnimeExtensionStoreRepository, AnimeExtensionStoreRepositoryImpl>(
            animeExtStoreRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<MangaExtensionStoreRepository, MangaExtensionStoreRepositoryImpl>(
            mangaExtStoreRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<RestoreRepository, RestoreRepositoryImpl>(restoreRepo, "repo")
        MetroInjektRegistrar.registerBinding<AnimeCategoryRepository, AnimeCategoryRepositoryImpl>(
            animeCategoryRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<MangaCategoryRepository, MangaCategoryRepositoryImpl>(
            mangaCategoryRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<CustomButtonRepository, CustomButtonRepositoryImpl>(
            customButtonRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<AnimeRelationRepository, AnimeRelationRepositoryImpl>(
            animeRelationRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<AnimeRepository, AnimeRepositoryImpl>(animeRepo, "repo")
        MetroInjektRegistrar.registerBinding<CustomAnimeRepository, CustomAnimeRepositoryImpl>(customAnimeRepo, "repo")
        MetroInjektRegistrar.registerBinding<CustomMangaRepository, CustomMangaRepositoryImpl>(customMangaRepo, "repo")
        MetroInjektRegistrar.registerBinding<MangaRepository, MangaRepositoryImpl>(mangaRepo, "repo")
        MetroInjektRegistrar.registerBinding<AnimeHistoryRepository, AnimeHistoryRepositoryImpl>(
            animeHistoryRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<MangaHistoryRepository, MangaHistoryRepositoryImpl>(
            mangaHistoryRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<ChapterRepository, ChapterRepositoryImpl>(chapterRepo, "repo")
        MetroInjektRegistrar.registerBinding<EpisodeRepository, EpisodeRepositoryImpl>(episodeRepo, "repo")
        MetroInjektRegistrar.registerBinding<EpisodeSegmentRepository, EpisodeSegmentRepositoryImpl>(
            episodeSegmentRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<ReleaseService, ReleaseServiceImpl>(releaseService, "repo")
        MetroInjektRegistrar.registerBinding<AnimeSourceRepository, AnimeSourceRepositoryImpl>(animeSourceRepo, "repo")
        MetroInjektRegistrar.registerBinding<AnimeStubSourceRepository, AnimeStubSourceRepositoryImpl>(
            animeStubSourceRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<FeedSavedSearchRepository, FeedSavedSearchRepositoryImpl>(
            feedSavedSearchRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<SavedSearchRepository, SavedSearchRepositoryImpl>(savedSearchRepo, "repo")
        MetroInjektRegistrar.registerBinding<MangaSourceRepository, MangaSourceRepositoryImpl>(mangaSourceRepo, "repo")
        MetroInjektRegistrar.registerBinding<MangaStubSourceRepository, MangaStubSourceRepositoryImpl>(
            mangaStubSourceRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<AnimeTrackRepository, AnimeTrackRepositoryImpl>(animeTrackRepo, "repo")
        MetroInjektRegistrar.registerBinding<MangaTrackRepository, MangaTrackRepositoryImpl>(mangaTrackRepo, "repo")
        MetroInjektRegistrar.registerBinding<AnimeUpdatesRepository, AnimeUpdatesRepositoryImpl>(
            animeUpdatesRepo,
            "repo",
        )
        MetroInjektRegistrar.registerBinding<MangaUpdatesRepository, MangaUpdatesRepositoryImpl>(
            mangaUpdatesRepo,
            "repo",
        )

        // Delayed tracking stores & jobs
        val delayedAnimeTrackingStore = DelayedAnimeTrackingStore()
        val delayedMangaTrackingStore = DelayedMangaTrackingStore()
        MetroInjektRegistrar.registerSingleton(delayedAnimeTrackingStore, "core")
        MetroInjektRegistrar.registerSingleton(delayedMangaTrackingStore, "core")
        MetroInjektRegistrar.registerSingleton(
            DelayedAnimeTrackingUpdateJob(delayedAnimeTrackingStore, animeTrackRepo, trackerManager),
            "core",
        )
        MetroInjektRegistrar.registerSingleton(
            DelayedMangaTrackingUpdateJob(delayedMangaTrackingStore, mangaTrackRepo, trackerManager),
            "core",
        )

        // 5. Domain Interactors (tachiyomi/domain, mihon/domain, eu/kanade/domain)
        val getAnime = GetAnime(animeRepo)
        val getManga = GetManga(mangaRepo)
        val getAnimeFavorites = GetAnimeFavorites(animeRepo)
        val getMangaFavorites = GetMangaFavorites(mangaRepo)
        val getAnimeCategories = GetAnimeCategories(animeCategoryRepo)
        val getMangaCategories = GetMangaCategories(mangaCategoryRepo)
        val getEpisodesByAnimeId = GetEpisodesByAnimeId(episodeRepo)
        val getChaptersByMangaId = GetChaptersByMangaId(chapterRepo)
        val setAnimeEpisodeFlags = SetAnimeEpisodeFlags(animeRepo)
        val setAnimeSeasonFlags = SetAnimeSeasonFlags(animeRepo)
        val setMangaChapterFlags = SetMangaChapterFlags(mangaRepo)
        val getSavedSearchById = GetSavedSearchById(savedSearchRepo)
        val getSavedSearchBySourceId = GetSavedSearchBySourceId(savedSearchRepo)
        val deleteEpisodeDownload = DeleteEpisodeDownload(animeDownloadManager)
        val deleteChapterDownload = DeleteChapterDownload(mangaDownloadManager)

        // Reuse inline helper via local helper object
        fun regI(block: () -> Unit) = block()
        regI {
            // eu.kanade.domain.*
            MetroInjektRegistrar.registerSingleton(deleteEpisodeDownload, "interactor")
            MetroInjektRegistrar.registerSingleton(deleteChapterDownload, "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeAudioLanguage(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetAnimeAutoDownload(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetAnimeViewerFlags(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                SyncRelatedAnimeWithSource(animeRepo, animeRelationRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(SyncSeasonsWithSource(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateAnime(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetExcludedScanlators(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetExcludedScanlators(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetMangaViewerFlags(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateManga(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeExtensionLanguages(animeExtensionManager), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeExtensionSources(), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeExtensionsByType(animeExtensionManager), "interactor")
            MetroInjektRegistrar.registerSingleton(TrustAnimeExtension(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaExtensionLanguages(mangaExtensionManager), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaExtensionSources(), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaExtensionsByType(mangaExtensionManager), "interactor")
            MetroInjektRegistrar.registerSingleton(TrustMangaExtension(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAvailableScanlators(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetReadStatus(chapterRepo, deleteChapterDownload), "interactor")
            MetroInjektRegistrar.registerSingleton(SyncChaptersWithSource(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetSeenStatus(episodeRepo, deleteEpisodeDownload), "interactor")
            MetroInjektRegistrar.registerSingleton(SyncEpisodesWithSource(episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                GetAnimeIncognitoState(basePreferences, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetAnimeSourcesWithFavoriteCount(animeSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetEnabledAnimeSources(animeSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetExhSavedSearch(getSavedSearchById, getSavedSearchBySourceId, filterSerializer),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetLanguagesWithAnimeSources(animeSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(InsertSavedSearch(savedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleAnimeIncognito(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleAnimeSource(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleAnimeSourcePin(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(SetMigrateSorting(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleLanguage(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(
                GetEnabledMangaSources(mangaSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetLanguagesWithMangaSources(mangaSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetMangaIncognitoState(basePreferences, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetMangaSourcesWithFavoriteCount(mangaSourceRepo, sourcePreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ToggleExcludeFromMangaDataSaver(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleMangaIncognito(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleMangaSource(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleMangaSourcePin(sourcePreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(AddAnimeTracks(animeTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RefreshAnimeTracks(animeTrackRepo, trackerManager), "interactor")
            MetroInjektRegistrar.registerSingleton(SyncEpisodeProgressWithTrack(episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                TrackEpisode(trackPreferences, trackerManager, animeTrackRepo, delayedAnimeTrackingStore),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(AddMangaTracks(mangaTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RefreshMangaTracks(mangaTrackRepo, trackerManager), "interactor")
            MetroInjektRegistrar.registerSingleton(SyncChapterProgressWithTrack(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                TrackChapter(trackPreferences, trackerManager, mangaTrackRepo, delayedMangaTrackingStore),
                "interactor",
            )

            // mihon.domain.*
            MetroInjektRegistrar.registerSingleton(AddAnimeExtensionStore(animeExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeExtensionStoreCountAsFlow(animeExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeExtensionStores(animeExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RemoveAnimeExtensionStore(animeExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateAnimeExtensionStores(animeExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(AddMangaExtensionStore(mangaExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaExtensionStoreCountAsFlow(mangaExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaExtensionStores(mangaExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RemoveMangaExtensionStore(mangaExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateMangaExtensionStores(mangaExtStoreRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                FilterChaptersForDownload(getChaptersByMangaId, downloadPreferences, getMangaCategories),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                FilterEpisodesForDownload(getEpisodesByAnimeId, downloadPreferences, getAnimeCategories, getAnime),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(UpdateAnimeFromRemote(animeRepo, episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                GetUpcomingAnime(animeRepo, episodeRepo, animeTrackRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                GetUpcomingManga(mangaRepo, chapterRepo, mangaTrackRepo),
                "interactor",
            )

            // tachiyomi.domain.category.*
            MetroInjektRegistrar.registerSingleton(
                CreateAnimeCategoryWithName(animeCategoryRepo, libraryPreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                DeleteAnimeCategory(animeCategoryRepo, libraryPreferences, downloadPreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(getAnimeCategories, "interactor")
            MetroInjektRegistrar.registerSingleton(GetVisibleAnimeCategories(animeCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(HideAnimeCategory(animeCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RenameAnimeCategory(animeCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ReorderAnimeCategory(animeCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                ResetAnimeCategoryFlags(libraryPreferences, animeCategoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(SetAnimeCategories(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetAnimeDisplayMode(libraryPreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(
                SetSortModeForAnimeCategory(libraryPreferences, animeCategoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ToggleSecretAnimeCategory(animeCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                CreateMangaCategoryWithName(mangaCategoryRepo, libraryPreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(
                DeleteMangaCategory(mangaCategoryRepo, libraryPreferences, downloadPreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(getMangaCategories, "interactor")
            MetroInjektRegistrar.registerSingleton(GetVisibleMangaCategories(mangaCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(HideMangaCategory(mangaCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RenameMangaCategory(mangaCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ReorderMangaCategory(mangaCategoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                ResetMangaCategoryFlags(libraryPreferences, mangaCategoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(SetMangaCategories(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetMangaDisplayMode(libraryPreferences), "interactor")
            MetroInjektRegistrar.registerSingleton(
                SetSortModeForMangaCategory(libraryPreferences, mangaCategoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ToggleSecretMangaCategory(mangaCategoryRepo), "interactor")

            // tachiyomi.domain.custombuttons.*
            MetroInjektRegistrar.registerSingleton(CreateCustomButton(customButtonRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(DeleteCustomButton(customButtonRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetCustomButtons(customButtonRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ReorderCustomButton(customButtonRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ToggleFavoriteCustomButton(customButtonRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateCustomButton(customButtonRepo), "interactor")

            // tachiyomi.domain.entries.*
            MetroInjektRegistrar.registerSingleton(
                AnimeFetchInterval(getEpisodesByAnimeId, libraryPreferences),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(getAnime, "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeByUrlAndSourceId(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getAnimeFavorites, "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeWithEpisodesAndSeasons(animeRepo, episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetCustomAnimeInfo(customAnimeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetDuplicateLibraryAnime(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetLibraryAnime(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetRelatedAnime(animeRelationRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(NetworkToLocalAnime(animeRepo, animeSourceManager), "interactor")
            MetroInjektRegistrar.registerSingleton(ResetAnimeViewerFlags(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(setAnimeEpisodeFlags, "interactor")
            MetroInjektRegistrar.registerSingleton(setAnimeSeasonFlags, "interactor")
            MetroInjektRegistrar.registerSingleton(SetCustomAnimeInfo(customAnimeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateAnimeNotes(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetCustomMangaInfo(customMangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetDuplicateLibraryManga(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetLibraryManga(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getManga, "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaByUrlAndSourceId(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getMangaFavorites, "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaWithChapters(mangaRepo, chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(MangaFetchInterval(getChaptersByMangaId), "interactor")
            MetroInjektRegistrar.registerSingleton(NetworkToLocalManga(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ResetMangaViewerFlags(mangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetCustomMangaInfo(customMangaRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(setMangaChapterFlags, "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateMangaNotes(mangaRepo), "interactor")

            // tachiyomi.domain.history.*
            MetroInjektRegistrar.registerSingleton(GetAnimeHistory(animeHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                GetNextEpisodes(getEpisodesByAnimeId, getAnime, animeHistoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(RemoveAnimeHistory(animeHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpsertAnimeHistory(animeHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaHistory(mangaHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                GetNextChapters(getChaptersByMangaId, getManga, mangaHistoryRepo),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(GetTotalReadDuration(mangaHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(RemoveMangaHistory(mangaHistoryRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpsertMangaHistory(mangaHistoryRepo), "interactor")

            // tachiyomi.domain.items.*
            MetroInjektRegistrar.registerSingleton(GetBookmarkedChaptersByMangaId(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetChapter(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetChapterByUrlAndMangaId(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getChaptersByMangaId, "interactor")
            MetroInjektRegistrar.registerSingleton(
                SetMangaDefaultChapterFlags(libraryPreferences, setMangaChapterFlags, getMangaFavorites),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ShouldUpdateDbChapter(), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateChapter(chapterRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetEpisode(episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetEpisodeByUrlAndAnimeId(episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getEpisodesByAnimeId, "interactor")
            MetroInjektRegistrar.registerSingleton(
                SetAnimeDefaultEpisodeFlags(libraryPreferences, setAnimeEpisodeFlags, getAnimeFavorites),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ShouldUpdateDbEpisode(), "interactor")
            MetroInjektRegistrar.registerSingleton(UpdateEpisode(episodeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetEpisodeSegments(episodeSegmentRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(SetEpisodeSegments(episodeSegmentRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeSeasonsByParentId(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(
                SetAnimeDefaultSeasonFlags(libraryPreferences, setAnimeSeasonFlags, getAnimeFavorites),
                "interactor",
            )
            MetroInjektRegistrar.registerSingleton(ShouldUpdateDbSeason(), "interactor")

            // tachiyomi.domain.release.*
            MetroInjektRegistrar.registerSingleton(GetApplicationRelease(releaseService), "interactor")

            // tachiyomi.domain.source.*
            MetroInjektRegistrar.registerSingleton(CountFeedSavedSearchBySourceId(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(CountFeedSavedSearchGlobal(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(DeleteFeedSavedSearchById(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(DeleteSavedSearchById(savedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeSourcesWithNonLibraryAnime(animeRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetFeedSavedSearchBySourceId(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetFeedSavedSearchGlobal(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetRemoteAnime(animeSourceRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(getSavedSearchById, "interactor")
            MetroInjektRegistrar.registerSingleton(getSavedSearchBySourceId, "interactor")
            MetroInjektRegistrar.registerSingleton(GetSavedSearchBySourceIdFeed(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetSavedSearchGlobalFeed(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(InsertFeedSavedSearch(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(ReorderFeed(feedSavedSearchRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaSourcesWithNonLibraryManga(mangaSourceRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetRemoteManga(mangaSourceRepo), "interactor")

            // tachiyomi.domain.track.*
            MetroInjektRegistrar.registerSingleton(DeleteAnimeTrack(animeTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetAnimeTracks(animeTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetTracksPerAnime(animeTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpsertAnimeTrack(animeTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(DeleteMangaTrack(mangaTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaTracks(mangaTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetTracksPerManga(mangaTrackRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(UpsertMangaTrack(mangaTrackRepo), "interactor")

            // tachiyomi.domain.updates.*
            MetroInjektRegistrar.registerSingleton(GetAnimeUpdates(animeUpdatesRepo), "interactor")
            MetroInjektRegistrar.registerSingleton(GetMangaUpdates(mangaUpdatesRepo), "interactor")
        }

        // 6. Flow 4: Player, Cast, opdetect & Torrent stack
        val playerCacheDir = File(paths.rootDir, "cache")
        val episodeAudioReader = EpisodeAudioReader(playerCacheDir)
        val opDetectJob = OpeningEndingDetectionJob(playerCacheDir, episodeAudioReader)
        val castManager = CastManager()
        val dlnaCastService = DlnaCastService()
        val lanStreamRelay = LanStreamRelay()
        val dlnaPlayback = DlnaPlayback()
        val castProgressSync = CastProgressSync()
        val googleCastServerRetry = GoogleCastServerRetry()
        val episodeCastSender = EpisodeCastSender()
        val hlsFormatProbe = HlsFormatProbe(networkHelper.client)
        val torrentStreamService = TorrentStreamService()
        val playerWindowLayoutObserver = PlayerWindowLayoutObserver()
        val playerObserver = PlayerObserver()
        val hosterStateWriter = HosterStateWriter()
        val trackSelect = TrackSelect()
        val aniSkipApi = AniSkipApi(json, networkHelper.client)
        val hosterCacheStore = HosterCacheStore(File(paths.rootDir, "hoster_cache.json"), json)
        val sourceServerNames = SourceServerNames(File(paths.rootDir, "source_server_names.json"))
        val lastPlayedVideoStore = LastPlayedVideoStore(File(paths.rootDir, "last_played_videos.json"))
        val rememberedTracksStore = RememberedTracksStore(File(paths.rootDir, "remembered_tracks.json"))
        val getCustomButtons = GetCustomButtons(customButtonRepo)
        VideoCacheProxy.init(File(playerCacheDir, "video")) { 256L * 1024L * 1024L }

        MetroInjektRegistrar.registerSingleton(episodeAudioReader, "core")
        MetroInjektRegistrar.registerSingleton(opDetectJob, "core")
        MetroInjektRegistrar.registerSingleton(castManager, "core")
        MetroInjektRegistrar.registerSingleton(dlnaCastService, "core")
        MetroInjektRegistrar.registerSingleton(lanStreamRelay, "core")
        MetroInjektRegistrar.registerSingleton(dlnaPlayback, "core")
        MetroInjektRegistrar.registerSingleton(castProgressSync, "core")
        MetroInjektRegistrar.registerSingleton(googleCastServerRetry, "core")
        MetroInjektRegistrar.registerSingleton(episodeCastSender, "core")
        MetroInjektRegistrar.registerSingleton(CastSessionManager.directCastController, "core")
        MetroInjektRegistrar.registerSingleton(hlsFormatProbe, "core")
        MetroInjektRegistrar.registerSingleton(torrentStreamService, "core")
        MetroInjektRegistrar.registerSingleton(
            eu.kanade.tachiyomi.data.torrent.service.TorrentServerService(torrentStreamService),
            "core",
        )
        MetroInjektRegistrar.registerSingleton(eu.kanade.tachiyomi.data.player.service.HttpServerService, "core")
        MetroInjektRegistrar.registerSingleton(eu.kanade.tachiyomi.data.player.service.SourceServerLeases, "core")
        MetroInjektRegistrar.registerSingleton(
            eu.kanade.tachiyomi.data.export.LibraryExporter(sqlDelight, extrasStore),
            "core",
        )
        MetroInjektRegistrar.registerSingleton(eu.kanade.tachiyomi.data.saver.ImageSaver(), "core")
        MetroInjektRegistrar.registerSingleton(
            eu.kanade.tachiyomi.data.updater.AppUpdateChecker(
                client = networkHelper.client,
                currentVersion = com.animetail.desktop.ui.DesktopAppState.APP_VERSION,
                releasesApiUrl = "https://api.github.com/repos/Animetailapp/Animetail/releases/latest",
            ),
            "core",
        )
        MetroInjektRegistrar.registerSingleton(playerWindowLayoutObserver, "core")
        MetroInjektRegistrar.registerSingleton(playerObserver, "core")
        MetroInjektRegistrar.registerSingleton(hosterStateWriter, "core")
        MetroInjektRegistrar.registerSingleton(trackSelect, "core")
        MetroInjektRegistrar.registerSingleton(aniSkipApi, "core")
        MetroInjektRegistrar.registerSingleton(hosterCacheStore, "core")
        MetroInjektRegistrar.registerSingleton(sourceServerNames, "core")
        MetroInjektRegistrar.registerSingleton(lastPlayedVideoStore, "core")
        MetroInjektRegistrar.registerSingleton(rememberedTracksStore, "core")

        // 7. ViewModel Factory (Flow 2: Browse & Extensions, Flow 4: Player)
        val viewModelFactory = MihonViewModelFactory().apply {
            register { AnimeSourcesViewModel(extensionManager, settingsStore) }
            register { MangaSourcesViewModel(extensionManager, settingsStore) }
            register { AnimeSourcesFilterViewModel(settingsStore) }
            register { MangaSourcesFilterViewModel(settingsStore) }
            register { AnimeExtensionsViewModel(extensionManager) }
            register { MangaExtensionsViewModel(extensionManager) }
            register { AnimeExtensionFilterViewModel(settingsStore) }
            register { MangaExtensionFilterViewModel(settingsStore) }
            register { GlobalAnimeSearchViewModel(extensionManager) }
            register { GlobalMangaSearchViewModel(extensionManager) }
            register { AnimeSearchViewModel(extensionManager) }
            register { MangaSearchViewModel(extensionManager) }
            register { MigrateAnimeSearchViewModel(extensionManager) }
            register { MigrateMangaSearchViewModel(extensionManager) }
            register {
                PlayerViewModel(
                    playerPreferences = playerPreferences,
                    audioPreferences = audioPreferences,
                    subtitlePreferences = subtitlePreferences,
                    decoderPreferences = decoderPreferences,
                    gesturePreferences = gesturePreferences,
                    castSubtitlePreferences = castSubtitlePreferences,
                    episodeRepository = episodeRepo,
                    episodeSegmentRepository = episodeSegmentRepo,
                    getCustomButtons = getCustomButtons,
                    castManager = castManager,
                    torrentStreamService = torrentStreamService,
                    opDetectJob = opDetectJob,
                )
            }
        }
        MetroInjektRegistrar.registerSingleton(AnimeCastController(), "core")
        MetroInjektRegistrar.registerSingleton(SaveImageNotifier(), "core")
        MetroInjektRegistrar.registerSingleton(ChapterLoader(), "core")
        viewModelFactory.register { ReaderSettingsViewModel(settingsStore) }

        // 8. Flow 6: Library update jobs/notifiers, ViewModels & all 50 Android App Migrations
        val animeLibraryUpdateNotifier = AnimeLibraryUpdateNotifier()
        val mangaLibraryUpdateNotifier = MangaLibraryUpdateNotifier()
        MetroInjektRegistrar.registerSingleton(animeLibraryUpdateNotifier, "core")
        MetroInjektRegistrar.registerSingleton(AnimeLibraryUpdateJob(animeLibraryUpdateNotifier), "core")
        MetroInjektRegistrar.registerSingleton(AnimeMetadataUpdateJob(animeLibraryUpdateNotifier), "core")
        MetroInjektRegistrar.registerSingleton(mangaLibraryUpdateNotifier, "core")
        MetroInjektRegistrar.registerSingleton(MangaLibraryUpdateJob(mangaLibraryUpdateNotifier), "core")
        MetroInjektRegistrar.registerSingleton(MangaMetadataUpdateJob(mangaLibraryUpdateNotifier), "core")

        viewModelFactory.register { AnimeLibraryViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { AnimeLibrarySettingsViewModel() }
        viewModelFactory.register { MangaLibraryViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { MangaLibrarySettingsViewModel() }
        viewModelFactory.register { AnimeUpdatesViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { MangaUpdatesViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { UpdatesSettingsViewModel() }
        viewModelFactory.register { AnimeHistoryViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { MangaHistoryViewModel(sqlDelight, extrasStore) }
        viewModelFactory.register { AnimeCategoryScreenModel(sqlDelight) }
        viewModelFactory.register { MangaCategoryScreenModel(sqlDelight) }
        viewModelFactory.register { HomeFeedScreenModel(sqlDelight, extrasStore) }
        viewModelFactory.register { LibraryUpdateErrorsViewModel(extrasStore) }

        // 9. Flow 7: Download Queue ViewModels
        viewModelFactory.register { AnimeDownloadQueueViewModel(animeDownloadManager) }
        viewModelFactory.register { MangaDownloadQueueViewModel(mangaDownloadManager) }

        // 10. Flow 8: Backup, Sync & Storage
        val backupProtoBuf = ProtoBuf { encodeDefaults = false }
        val backupNotifier = BackupNotifier()
        val backupDecoder = BackupDecoder(backupProtoBuf)
        val backupFileValidator = BackupFileValidator(
            backupDecoder = backupDecoder,
            mangaSourceExists = { id -> extensionManager.getMangaSource(id) != null },
            animeSourceExists = { id -> extensionManager.getAnimeSource(id) != null },
            trackerInfo = { id -> trackerManager.get(id)?.let { it.name to it.isLoggedIn } },
        )
        val backupCreator = BackupCreator(backupProtoBuf)
        val backupCreateJob = BackupCreateJob(backupNotifier)
        val backupRestorer = BackupRestorer(backupDecoder, backupNotifier)
        val backupRestoreJob = BackupRestoreJob(backupNotifier)
        MetroInjektRegistrar.registerSingleton(backupNotifier, "backup")
        MetroInjektRegistrar.registerSingleton(backupDecoder, "backup")
        MetroInjektRegistrar.registerSingleton(backupFileValidator, "backup")
        MetroInjektRegistrar.registerSingleton(backupCreator, "backup")
        MetroInjektRegistrar.registerSingleton(backupCreateJob, "backup")
        MetroInjektRegistrar.registerSingleton(backupRestorer, "backup")
        MetroInjektRegistrar.registerSingleton(backupRestoreJob, "backup")
        MetroInjektRegistrar.registerSingleton(AnimeBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(MangaBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(AnimeCategoriesBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(MangaCategoriesBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(AnimeSourcesBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(MangaSourcesBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(CustomButtonBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(ExtensionsBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(ExtensionStoresBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(PreferenceBackupCreator(), "backup")
        MetroInjektRegistrar.registerSingleton(AnimeRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(MangaRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(AnimeCategoriesRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(MangaCategoriesRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(CustomButtonRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(ExtensionsRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(ExtensionStoreRestorer(), "backup")
        MetroInjektRegistrar.registerSingleton(PreferenceRestorer(), "backup")

        val syncNotifier = SyncNotifier()
        val syncYomiService = SyncYomiSyncService(
            client = networkHelper.client,
            hostProvider = { settingsStore.current.syncYomiUrl },
            apiKeyProvider = { settingsStore.current.syncYomiApiKey },
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            tempDir = File(paths.rootDir, "cache/sync"),
            settingsStore = settingsStore,
        )
        val gdriveSyncService = GoogleDriveSyncService(
            client = networkHelper.client,
            tokenProvider = { settingsStore.current.googleDriveToken },
            sqlDelight = sqlDelight,
            extrasStore = extrasStore,
            tempDir = File(paths.rootDir, "cache/gdrive"),
            settingsStore = settingsStore,
        )
        val syncManager = SyncManager(
            services = listOf(syncYomiService, gdriveSyncService),
            activeIndexProvider = {
                val s = settingsStore.current
                when {
                    s.syncYomiUrl.isNotBlank() && s.syncYomiApiKey.isNotBlank() -> 0
                    s.googleDriveToken.isNotBlank() -> 1
                    else -> -1
                }
            },
        )
        MetroInjektRegistrar.registerSingleton(syncNotifier, "sync")
        MetroInjektRegistrar.registerSingleton(syncYomiService, "sync")
        MetroInjektRegistrar.registerSingleton(gdriveSyncService, "sync")
        MetroInjektRegistrar.registerSingleton(syncManager, "sync")
        MetroInjektRegistrar.registerSingleton(SyncDataJob, "sync")

        viewModelFactory.register {
            AnimeStorageViewModel(
                sqlDelight = sqlDelight,
                itemsProvider = { category -> buildStorageItems(MediaType.ANIME, category, downloadManager) },
                onDeleteEntry = { id ->
                    deleteStorageEntry(sqlDelight, extrasStore, MediaType.ANIME, id, downloadManager)
                },
            )
        }
        viewModelFactory.register {
            MangaStorageViewModel(
                sqlDelight = sqlDelight,
                itemsProvider = { category -> buildStorageItems(MediaType.MANGA, category, downloadManager) },
                onDeleteEntry = { id ->
                    deleteStorageEntry(sqlDelight, extrasStore, MediaType.MANGA, id, downloadManager)
                },
            )
        }

        // 11. Flow 10: More, Settings, Stats, Editor & Custom Buttons ViewModels
        viewModelFactory.register {
            AnimeStatsViewModel(
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                downloadedCountProvider = {
                    downloadManager?.getDownloadedTitles()
                        ?.filter { it.entry.mediaType == MediaType.ANIME }
                        ?.sumOf { it.downloadedCount }
                        ?: 0
                },
                trackerCountProvider = {
                    trackerManager.trackers.count { it.isLoggedIn }
                },
            )
        }
        viewModelFactory.register {
            MangaStatsViewModel(
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                downloadedCountProvider = {
                    downloadManager?.getDownloadedTitles()
                        ?.filter { it.entry.mediaType == MediaType.MANGA }
                        ?.sumOf { it.downloadedCount }
                        ?: 0
                },
                trackerCountProvider = {
                    trackerManager.trackers.count { it.isLoggedIn }
                },
            )
        }
        viewModelFactory.register {
            ExtensionStoresViewModel(
                initialStores = sqlDelight.getExtensionRepos(null, extrasStore).map { repo ->
                    ExtensionStoreEntry(
                        baseUrl = repo.baseUrl,
                        name = repo.name,
                        website = repo.baseUrl,
                    )
                },
            )
        }
        viewModelFactory.register {
            PlayerSettingsCustomButtonScreenModel(
                initialButtons = sqlDelight.getCustomButtons().map { btn ->
                    CustomButtonEntry(
                        id = btn.id,
                        name = btn.name,
                        isFavorite = btn.isFavorite,
                        content = btn.content,
                        longPressContent = btn.longPressContent,
                        onStartup = btn.onStartup,
                    )
                },
                onPersist = { updated ->
                    val existingIds = sqlDelight.getCustomButtons().map { it.id }.toSet()
                    val updatedIds = updated.map { it.id }.toSet()
                    existingIds.filterNot { it in updatedIds }.forEach { sqlDelight.deleteCustomButtonById(it) }
                    updated.forEachIndexed { index, entry ->
                        sqlDelight.upsertCustomButton(
                            CustomButtonItem(
                                id = entry.id,
                                name = entry.name,
                                isFavorite = entry.isFavorite,
                                sortIndex = index.toLong(),
                                content = entry.content,
                                longPressContent = entry.longPressContent,
                                onStartup = entry.onStartup,
                            ),
                        )
                    }
                    sqlDelight.triggerRefresh()
                },
            )
        }
        viewModelFactory.register {
            PlayerSettingsEditorScreenModel(configDir = File(paths.rootDir, "mpv"))
        }

        MetroInjektRegistrar.registerSingleton(viewModelFactory, "core")

        val migrations: List<Migration> = listOf(
            // Direct appPureJvm migrations (15)
            TrustExtensionRepositoryMigration(sourcePreferences, animeExtStoreRepo, mangaExtStoreRepo),
            ContentWarningMigration(preferenceStore, sourcePreferences),
            ResetSortPreferenceRemovedMigration(context, libraryPreferences),
            MigrateToTriStateMigration(context, libraryPreferences),
            ResetRotationMigration(context),
            MigrateSortingModeMigration(context, libraryPreferences),
            AddAllLangMigration(sourcePreferences),
            RenameEnumMigration(context, libraryPreferences),
            MergeSortTypeDirectionMigration(context, libraryPreferences),
            MoveChapterPreferencesMigration(context, libraryPreferences),
            DontRunJobsMigration(libraryPreferences),
            ExternalRepoMigration(sourcePreferences),
            PrivatePreferenceMigration(preferenceStore),
            PermaTrustExtensionsMigration(context),
            CategoryPreferencesCleanupMigration(
                libraryPreferences,
                downloadPreferences,
                getAnimeCategories,
                getMangaCategories,
            ),
            // Ported desktop migrations (35)
            InternalChapterCacheDirMigration(context),
            CoverToExternalFileMigration(context),
            VerticalNavigatorMigration(preferenceStore),
            DeleteExternalChapterCacheDirMigration(context),
            ForceMALLogOutMigration(preferenceStore),
            DOHMigration(context, networkPreferences),
            MigrateRotationViewerValuesMigration(preferenceStore),
            RemoveOneTwoHourUpdateMigration(preferenceStore),
            SetupBackgroundTasksMigration(preferenceStore),
            RemoveQuickUpdateMigration(preferenceStore),
            CombineUpdateRestrictionMigration(context, libraryPreferences),
            MigrateSecureScreenMigration(preferenceStore),
            RemoveReaderTapMigration(preferenceStore),
            EnableAutoBackupMigration(preferenceStore),
            SplitPreferencesMigration(preferenceStore),
            PlayerPreferenceMigration(preferenceStore),
            MovePlayerPreferencesMigration(preferenceStore),
            RemoveBackgroundJobsMigration(preferenceStore),
            MigrateTriStateMigration(preferenceStore),
            RelativeTimestampMigration(preferenceStore),
            NoAppStateMigration(context, preferenceStore),
            NavigationOptionsMigration(preferenceStore),
            LogOutMALMigration(preferenceStore),
            EnumsMigration(preferenceStore),
            VideoPlayerPreferenceMigration(preferenceStore),
            VideoOrientationMigration(preferenceStore),
            PrefLangMigration(preferenceStore),
            SubtitleAssEnumMigration(preferenceStore),
            ForceSubtitleAssOverrideMigration(preferenceStore),
            HorizontalSwipeGestureMigration(preferenceStore),
            LogOutSimklAuthV1Migration(preferenceStore),
            InstallationIdMigration(preferenceStore),
            SetupAnimeLibraryUpdateMigration(preferenceStore),
            SetupBackupCreateMigration(preferenceStore),
            SetupMangaLibraryUpdateMigration(preferenceStore),
        )
        val lastVersionPref = preferenceStore.getInt("last_version_code", 0)
        val oldVersion = lastVersionPref.get()
        val targetVersion = 150
        runCatching {
            Migrator.initialize(
                old = oldVersion,
                new = targetVersion,
                migrations = migrations,
                dryrun = false,
                onMigrationComplete = { lastVersionPref.set(targetVersion) },
            )
        }
        MetroInjektRegistrar.registerSingleton(migrations, "migration")
    }

    private val STORAGE_CHART_COLORS = listOf(
        Color(0xFF6750A4),
        Color(0xFF006A6A),
        Color(0xFF984061),
        Color(0xFF3F5AA9),
        Color(0xFF7D5260),
        Color(0xFF4F6A23),
        Color(0xFF9C4146),
        Color(0xFF0061A4),
    )

    private fun buildStorageItems(
        mediaType: MediaType,
        category: Category,
        downloadManager: DownloadManager?,
    ): List<StorageItem> {
        if (downloadManager == null) return emptyList()
        return downloadManager.getDownloadedTitles()
            .asSequence()
            .filter { it.entry.mediaType == mediaType }
            .filter { summary ->
                when (category.id) {
                    -1L -> true
                    Category.UNCATEGORIZED_ID -> summary.entry.categoryIds.isEmpty()
                    else -> category.id in summary.entry.categoryIds
                }
            }
            .sortedByDescending { it.totalSizeBytes }
            .mapIndexed { index, summary ->
                StorageItem(
                    id = summary.entry.id,
                    title = summary.entry.effectiveTitle,
                    size = summary.totalSizeBytes,
                    thumbnail = summary.entry.effectiveCoverUrl,
                    entriesCount = summary.downloadedCount,
                    color = STORAGE_CHART_COLORS[index % STORAGE_CHART_COLORS.size],
                )
            }
            .toList()
    }

    private fun deleteStorageEntry(
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore,
        mediaType: MediaType,
        id: Long,
        downloadManager: DownloadManager?,
    ) {
        val manager = downloadManager ?: return
        val entry = sqlDelight.getEntryById(id, mediaType, extrasStore) ?: return
        manager.deleteAllDownloadsForEntry(entry)
    }
}
