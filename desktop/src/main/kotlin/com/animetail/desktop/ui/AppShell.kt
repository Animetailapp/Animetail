package com.animetail.desktop.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.AnimetailLogoVector
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import eu.kanade.presentation.category.CategoriesManagerScreen
import eu.kanade.presentation.components.AppStateBanners
import eu.kanade.presentation.components.SwipeableSnackbar
import eu.kanade.presentation.components.libraryprogress.LibraryProgressBanner
import eu.kanade.presentation.download.library.DownloadQueueScreen
import eu.kanade.presentation.download.library.DownloadsLibraryScreen
import eu.kanade.presentation.history.anime.HistoryScreen
import eu.kanade.presentation.home.HomeFeedScreen
import eu.kanade.presentation.library.anime.LibraryScreen
import eu.kanade.presentation.libraryupdateerror.LibraryUpdateErrorsScreen
import eu.kanade.presentation.more.onboarding.OnboardingScreen
import eu.kanade.presentation.more.settings.screen.SettingsScreen
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreen
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresViewModel
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreen
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorFileItem
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorScreenState
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.codeeditor.CodeEditScreen
import eu.kanade.presentation.more.settings.screen.player.editor.codeeditor.CodeEditScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorCreateFileDialog
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorDeleteFileDialog
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorScreen
import eu.kanade.presentation.updates.anime.UpdatesScreen
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceScreen
import eu.kanade.tachiyomi.ui.browse.anime.source.feed.SourceFeedScreen
import eu.kanade.tachiyomi.ui.browse.manga.source.browse.BrowseMangaSourceScreen
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType
import eu.kanade.tachiyomi.ui.deeplink.anime.DeepLinkAnimeScreen
import eu.kanade.tachiyomi.ui.deeplink.manga.DeepLinkMangaScreen
import eu.kanade.tachiyomi.ui.libraryupdateerror.LibraryUpdateErrorsScreen
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.more.NetworkStreamScreen
import eu.kanade.tachiyomi.ui.more.NewUpdateScreen
import eu.kanade.tachiyomi.ui.player.EmbeddedPlayerScreen
import eu.kanade.tachiyomi.ui.player.controls.PlayerOverlayDialog
import eu.kanade.tachiyomi.ui.reader.MangaReaderScreen
import eu.kanade.tachiyomi.ui.stats.StatsTab
import eu.kanade.tachiyomi.ui.storage.StorageTab
import mihon.feature.migration.list.MigrationScreen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Explore
import mihon.icons.materialsymbols.rounded.NewReleases
import tachiyomi.domain.library.service.LibraryPreferences.ProgressBannerStyle
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen as AnimeMediaDetailScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen as MangaMediaDetailScreen

internal fun routeDisplayLabel(route: DesktopRoute, strings: DesktopStrings): String = when (route) {
    is DesktopRoute.Home -> strings.getOrDefault("label_home", "Home")

    is DesktopRoute.Library -> if (route.mediaType == MediaType.ANIME) {
        strings.getOrDefault("label_anime", "Anime")
    } else {
        strings.getOrDefault("label_manga", "Manga")
    }

    is DesktopRoute.Updates -> strings.getOrDefault("label_recent_updates", "Updates")

    is DesktopRoute.Browse -> strings.getOrDefault("browse", "Browse")

    is DesktopRoute.History -> strings.getOrDefault("label_recent_manga", "History")

    is DesktopRoute.More -> strings.getOrDefault("label_more", "More")

    is DesktopRoute.Settings -> strings.getOrDefault("label_settings", "Settings")

    is DesktopRoute.Stats -> strings.getOrDefault("label_stats", "Statistics")

    is DesktopRoute.Storage -> strings.getOrDefault("label_data_storage", "Data and storage")

    is DesktopRoute.DownloadQueue -> strings.getOrDefault("label_download_queue", "Download queue")

    is DesktopRoute.DownloadsLibrary -> strings.getOrDefault("pref_category_downloads", "Downloads")

    is DesktopRoute.LibraryUpdateErrors -> strings.getOrDefault("updating_library", "Updating library")

    is DesktopRoute.Migration -> strings.getOrDefault("label_migration", "Migrate")

    is DesktopRoute.CategoriesManager -> strings.getOrDefault("categories", "Categories")

    is DesktopRoute.NewUpdate -> strings.getOrDefault(
        "update_check_notification_update_available",
        "New version available",
    )

    is DesktopRoute.NetworkStream -> strings.getOrDefault("network_stream", "Network stream")

    is DesktopRoute.CustomButtons -> strings.getOrDefault("pref_player_custom_button", "Custom buttons")

    is DesktopRoute.ExtensionStores -> strings.getOrDefault("label_anime_extension_repos", "Extension stores")

    is DesktopRoute.MpvEditor -> strings.getOrDefault("pref_player_editor", "Script editor")

    is DesktopRoute.DeepLink -> route.query.ifBlank { strings.getOrDefault("browse", "Browse") }

    is DesktopRoute.SourceCatalog -> route.source.name

    is DesktopRoute.SourceFeed -> route.source.name

    is DesktopRoute.Detail -> route.entry.effectiveTitle

    is DesktopRoute.Player -> route.entry.effectiveTitle

    is DesktopRoute.Reader -> route.entry.effectiveTitle
}

@Composable
fun AppShell(appState: DesktopAppState) {
    val strings = LocalStrings.current
    val route by appState.currentRoute.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val videoPicker by appState.videoPicker.collectAsState()
    val activeDownloads by appState.downloadManager.activeCount.collectAsState()
    val updateProgress by appState.updateProgress.collectAsState()
    val isAppLocked by appState.isAppLocked.collectAsState()
    val extensionUpdatesCount by appState.extensionUpdatesCount.collectAsState()
    val showShortcutsDialog by appState.showShortcutsDialog.collectAsState()
    val pendingBackupRestore by appState.pendingBackupRestore.collectAsState()
    val isRestoringBackup by appState.isRestoringBackup.collectAsState()
    val isDraggingFile by appState.isDraggingFile.collectAsState()
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val unseenUpdatesCount = remember(dbVersion) {
        runCatching { appState.sqlDelight.getUnseenUpdatesCount() }.getOrDefault(0)
    }
    val isFullscreenContent = route is DesktopRoute.Reader || route is DesktopRoute.Player

    if (isAppLocked) {
        AppLockScreen(
            onUnlock = { pin -> appState.unlockApp(pin) },
        )
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            appState = appState,
            onFinish = {
                appState.settingsStore.update { it.copy(onboardingCompleted = true) }
            },
        )
        return
    }

    LaunchedEffect(route, strings.languageTag) {
        if (!isFullscreenContent) {
            val label = routeDisplayLabel(route, strings)
            if (label.isNotBlank()) {
                appState.discordRpc.updateBrowsing(label)
            }
        }
    }

    val homeLabel = stringRes("label_home", "Home")
    val animeLabel = stringRes("label_anime", "Anime")
    val mangaLabel = stringRes("label_manga", "Manga")
    val updatesLabel = stringRes("label_recent_updates", "Updates")
    val historyLabel = stringRes("label_recent_manga", "History")
    val browseLabel = stringRes("browse", "Browse")
    val moreLabel = stringRes("label_more", "More")
    val shortcutsLabel = stringRes("desktop_shortcuts", "Keyboard shortcuts")
    var railExpanded by remember { mutableStateOf(false) }
    var showGlobalCastDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(appState.snackbarHostState) { data ->
                    SwipeableSnackbar(data)
                }
            },
            bottomBar = {
                if (!isFullscreenContent) {
                    eu.kanade.tachiyomi.ui.player.cast.CastMiniController(
                        onOpen = { showGlobalCastDialog = true },
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (!isFullscreenContent) {
                    val animeSelected = (route as? DesktopRoute.Library)?.mediaType == MediaType.ANIME
                    val mangaSelected = (route as? DesktopRoute.Library)?.mediaType == MediaType.MANGA
                    val browseSelected = route is DesktopRoute.Browse ||
                        route is DesktopRoute.SourceCatalog ||
                        route is DesktopRoute.SourceFeed
                    val moreSelected = route is DesktopRoute.More ||
                        route is DesktopRoute.Settings ||
                        route is DesktopRoute.Stats ||
                        route is DesktopRoute.Storage ||
                        route is DesktopRoute.DownloadQueue ||
                        route is DesktopRoute.DownloadsLibrary ||
                        route is DesktopRoute.LibraryUpdateErrors ||
                        route is DesktopRoute.Migration ||
                        route is DesktopRoute.CategoriesManager ||
                        route is DesktopRoute.NewUpdate ||
                        route is DesktopRoute.NetworkStream ||
                        route is DesktopRoute.CustomButtons ||
                        route is DesktopRoute.ExtensionStores ||
                        route is DesktopRoute.MpvEditor

                    val navItems = buildList {
                        if (settings.showHomeTab) {
                            add(
                                ShellNavItem(
                                    label = homeLabel,
                                    selected = route is DesktopRoute.Home,
                                    selectedIcon = Icons.Filled.Home,
                                    unselectedIcon = Icons.Outlined.Home,
                                    onClick = { appState.navigateRoot(DesktopRoute.Home) },
                                ),
                            )
                        }
                        add(
                            ShellNavItem(
                                label = animeLabel,
                                selected = animeSelected,
                                selectedIcon = Icons.Filled.VideoLibrary,
                                unselectedIcon = Icons.Outlined.VideoLibrary,
                                onClick = { appState.navigateRoot(DesktopRoute.Library(MediaType.ANIME)) },
                            ),
                        )
                        add(
                            ShellNavItem(
                                label = mangaLabel,
                                selected = mangaSelected,
                                selectedIcon = Icons.Filled.CollectionsBookmark,
                                unselectedIcon = Icons.Outlined.CollectionsBookmark,
                                onClick = { appState.navigateRoot(DesktopRoute.Library(MediaType.MANGA)) },
                            ),
                        )
                        if (settings.showUpdatesTab) {
                            add(
                                ShellNavItem(
                                    label = updatesLabel,
                                    selected = route is DesktopRoute.Updates,
                                    selectedIcon = MaterialSymbols.Rounded.NewReleases,
                                    unselectedIcon = MaterialSymbols.Rounded.NewReleases,
                                    badgeCount = if (settings.libraryUpdateShowTabBadge) unseenUpdatesCount else 0,
                                    onClick = { appState.navigateRoot(DesktopRoute.Updates) },
                                ),
                            )
                        }
                        if (settings.showHistoryTab) {
                            add(
                                ShellNavItem(
                                    label = historyLabel,
                                    selected = route is DesktopRoute.History,
                                    selectedIcon = Icons.Filled.History,
                                    unselectedIcon = Icons.Outlined.History,
                                    onClick = { appState.navigateRoot(DesktopRoute.History) },
                                ),
                            )
                        }
                        add(
                            ShellNavItem(
                                label = browseLabel,
                                selected = browseSelected,
                                selectedIcon = MaterialSymbols.Rounded.Explore,
                                unselectedIcon = MaterialSymbols.Rounded.Explore,
                                badgeCount = extensionUpdatesCount,
                                onClick = { appState.navigateRoot(DesktopRoute.Browse()) },
                            ),
                        )
                        add(
                            ShellNavItem(
                                label = moreLabel,
                                selected = moreSelected,
                                selectedIcon = Icons.Filled.MoreHoriz,
                                unselectedIcon = Icons.Outlined.MoreHoriz,
                                badgeCount = activeDownloads,
                                onClick = { appState.navigateRoot(DesktopRoute.More) },
                            ),
                        )
                    }

                    DesktopNavigationRail(
                        items = navItems,
                        expanded = railExpanded,
                        showCollapsedLabels = settings.showBottomBarLabels,
                        shortcutsLabel = shortcutsLabel,
                        onToggleExpanded = { railExpanded = !railExpanded },
                        onOpenShortcuts = { appState.toggleShortcutsDialog() },
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (!isFullscreenContent) {
                        AppStateBanners(
                            downloadedOnlyMode = settings.downloadedOnly,
                            incognitoMode = settings.incognitoMode,
                        )
                        val jobState by appState.libraryJobProgress.state.collectAsState()
                        var progressExpanded by remember { mutableStateOf(false) }
                        LibraryProgressBanner(
                            state = jobState,
                            style = ProgressBannerStyle.DETAILED,
                            expanded = progressExpanded,
                            onExpandedChange = { progressExpanded = it },
                            onCancel = { appState.stopLibraryUpdate() },
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (val r = route) {
                            is DesktopRoute.Home -> eu.kanade.tachiyomi.ui.home.HomeTab.Content(appState)

                            is DesktopRoute.Library -> if (r.mediaType == MediaType.MANGA) {
                                eu.kanade.tachiyomi.ui.library.manga.MangaLibraryTab.Content(appState)
                            } else {
                                eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryTab.Content(appState)
                            }

                            is DesktopRoute.Updates -> eu.kanade.tachiyomi.ui.updates.UpdatesTab.Content(appState)

                            is DesktopRoute.Browse -> BrowseTab(appState, r.initialQuery, r.initialTab)

                            is DesktopRoute.History -> HistoryScreen(appState)

                            is DesktopRoute.More -> MoreTab.Content(appState)

                            is DesktopRoute.Settings -> SettingsScreen(appState, r.initialCategory)

                            is DesktopRoute.Stats -> StatsTab.Content(appState)

                            is DesktopRoute.NewUpdate -> {
                                val model = remember(r.release) { appState.createNewUpdateScreenModel(r.release) }
                                NewUpdateScreen(
                                    screenModel = model,
                                    onOpenInBrowser = { url ->
                                        runCatching {
                                            if (java.awt.Desktop.isDesktopSupported()) {
                                                java.awt.Desktop.getDesktop().browse(java.net.URI(url))
                                            }
                                        }
                                    },
                                    onAcceptUpdate = {
                                        model.setDownloading(true)
                                        runCatching {
                                            if (java.awt.Desktop.isDesktopSupported()) {
                                                java.awt.Desktop.getDesktop().browse(java.net.URI(r.release.releaseUrl))
                                            }
                                        }
                                    },
                                    onRejectUpdate = { appState.pop() },
                                ).Content()
                            }

                            is DesktopRoute.NetworkStream -> NetworkStreamScreen.Content(
                                onPlayUrl = { url -> appState.openDirectStream(title = url, url = url) },
                                onNavigateUp = { appState.pop() },
                            )

                            is DesktopRoute.Storage -> StorageTab.Content(appState)

                            is DesktopRoute.CustomButtons -> {
                                val vm = remember(appState) {
                                    appState.viewModelFactory.create<PlayerSettingsCustomButtonScreenModel>()
                                }
                                PlayerSettingsCustomButtonScreen(
                                    screenModel = vm,
                                    navigateUp = { appState.pop() },
                                )
                            }

                            is DesktopRoute.ExtensionStores -> {
                                val vm = remember(appState) {
                                    appState.viewModelFactory.create<ExtensionStoresViewModel>()
                                }
                                ExtensionStoresScreen(
                                    viewModel = vm,
                                    onOpenWebsite = { store ->
                                        runCatching {
                                            if (java.awt.Desktop.isDesktopSupported()) {
                                                java.awt.Desktop.getDesktop().browse(java.net.URI(store.website))
                                            }
                                        }
                                    },
                                    navigateUp = { appState.pop() },
                                )
                            }

                            is DesktopRoute.MpvEditor -> {
                                val vm = remember(appState) {
                                    appState.viewModelFactory.create<PlayerSettingsEditorScreenModel>()
                                }
                                val editorState by vm.state.collectAsState()
                                var editingFile by remember { mutableStateOf<PlayerEditorFileItem?>(null) }
                                val activeFile = editingFile
                                if (activeFile != null) {
                                    val codeVm = remember(activeFile.file.absolutePath) {
                                        CodeEditScreenModel(activeFile.file)
                                    }
                                    CodeEditScreen(
                                        screenModel = codeVm,
                                        navigateUp = {
                                            editingFile = null
                                            vm.refresh()
                                        },
                                    )
                                } else {
                                    EditorScreen(
                                        state = editorState,
                                        onSelectType = vm::selectType,
                                        onClickCreate = { vm.setCreateDialogVisible(true) },
                                        onClickFile = { editingFile = it },
                                        onClickDelete = { vm.setDeleteTarget(it) },
                                        navigateUp = { appState.pop() },
                                    )
                                    val s = editorState as? PlayerEditorScreenState.Success
                                    if (s?.showCreateDialog == true) {
                                        EditorCreateFileDialog(
                                            onDismissRequest = { vm.setCreateDialogVisible(false) },
                                            onConfirm = { name ->
                                                val created = vm.createFile(name, s.selectedType)
                                                vm.setCreateDialogVisible(false)
                                                editingFile = PlayerEditorFileItem(created, s.selectedType)
                                            },
                                        )
                                    }
                                    s?.deleteTarget?.let { target ->
                                        EditorDeleteFileDialog(
                                            fileName = target.file.name,
                                            onDismissRequest = { vm.setDeleteTarget(null) },
                                            onDelete = { vm.deleteFile(target) },
                                        )
                                    }
                                }
                            }

                            is DesktopRoute.DeepLink -> when (r.type) {
                                DeepLinkScreenType.ANIME -> DeepLinkAnimeScreen(
                                    query = r.query,
                                    appState = appState,
                                    onSearchFallback = { q ->
                                        appState.navigateRoot(DesktopRoute.Browse(initialQuery = q, initialTab = 0))
                                    },
                                )

                                DeepLinkScreenType.MANGA -> DeepLinkMangaScreen(
                                    query = r.query,
                                    appState = appState,
                                    onSearchFallback = { q ->
                                        appState.navigateRoot(DesktopRoute.Browse(initialQuery = q, initialTab = 1))
                                    },
                                )
                            }

                            is DesktopRoute.DownloadQueue -> DownloadQueueScreen(appState)

                            is DesktopRoute.DownloadsLibrary -> DownloadsLibraryScreen(appState)

                            is DesktopRoute.LibraryUpdateErrors -> LibraryUpdateErrorsScreen(appState)

                            is DesktopRoute.Migration -> MigrationScreen(appState, r.entry)

                            is DesktopRoute.CategoriesManager -> CategoriesTab.Content(appState)

                            is DesktopRoute.SourceCatalog -> if (r.source.mediaType == MediaType.MANGA) {
                                BrowseMangaSourceScreen(appState, r.source, r.initialQuery)
                            } else {
                                BrowseAnimeSourceScreen(appState, r.source, r.initialQuery)
                            }

                            is DesktopRoute.SourceFeed -> SourceFeedScreen(appState, r.source)

                            is DesktopRoute.Detail -> if (r.entry.mediaType == MediaType.MANGA) {
                                MangaMediaDetailScreen(appState = appState, entry = r.entry)
                            } else {
                                AnimeMediaDetailScreen(appState = appState, entry = r.entry)
                            }

                            is DesktopRoute.Player -> EmbeddedPlayerScreen(
                                appState = appState,
                                entry = r.entry,
                                initialEpisode = r.episode,
                                allEpisodes = r.allEpisodes,
                                offlineFileResolver = { ent, ep ->
                                    appState.downloadManager.getDownloadedEpisodeFile(ent, ep)
                                },
                                skipTimesLoader = { ent, ep ->
                                    if (!settings.aniSkipEnabled) {
                                        emptyList()
                                    } else {
                                        val malId = appState.sqlDelight.getTracksByEntryId(ent.mediaType, ent.id)
                                            .firstOrNull { it.trackerId == TrackerIds.MY_ANIME_LIST }
                                            ?.remoteId
                                            ?: appState.aniSkipService.resolveMalIdFromTitle(ent.effectiveTitle)
                                        if (malId != null && malId > 0L) {
                                            appState.aniSkipService.fetchSkipTimes(malId, ep.episodeNumber)
                                        } else {
                                            emptyList()
                                        }
                                    }
                                },
                                onWatchPresence = { title, episode, cover, startSec, endSec ->
                                    appState.discordRpc.updateWatching(
                                        title = title,
                                        episodeName = episode,
                                        coverUrl = cover,
                                        startEpochSec = startSec,
                                        endEpochSec = endSec,
                                    )
                                },
                                directStreamVideo = r.directStreamVideo,
                            )

                            is DesktopRoute.Reader -> MangaReaderScreen(
                                appState = appState,
                                entry = r.entry,
                                initialChapter = r.chapter,
                                allChapters = r.allChapters,
                                offlineChapterResolver = { ent, ch ->
                                    appState.downloadManager.getDownloadedChapterPath(ent, ch)
                                },
                                onReadPresence = { title, chapter, pageInfo, cover ->
                                    appState.discordRpc.updateReading(
                                        title = title,
                                        chapterName = chapter,
                                        pageInfo = pageInfo,
                                        coverUrl = cover,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        if (isDraggingFile && !isFullscreenContent) {
            FileDropOverlay()
        }

        if (!isFullscreenContent) {
            val castStateForSync by com.animetail.desktop.player.CastSessionManager.state.collectAsState()
            val directDevForSync by com.animetail.desktop.player.CastSessionManager
                .directCastController.connectedDevice.collectAsState()
            var lastSavedCastEpId by remember { mutableStateOf(-1L) }
            var lastSavedCastPos by remember { mutableStateOf(-1L) }
            var lastSavedCastStatus by remember {
                mutableStateOf(com.animetail.desktop.player.CastPlaybackStatus.DISCONNECTED)
            }
            LaunchedEffect(
                castStateForSync.connectedDevice,
                directDevForSync,
                castStateForSync.currentItem?.episodeId,
                castStateForSync.positionSeconds.toLong(),
                castStateForSync.durationSeconds.toLong(),
                castStateForSync.status,
            ) {
                val isConnected = castStateForSync.connectedDevice != null || directDevForSync != null
                val item = castStateForSync.currentItem
                val posSec = castStateForSync.positionSeconds.toLong()
                val durSec = castStateForSync.durationSeconds.toLong().coerceAtLeast(0L)
                if (!isConnected || item == null || item.episodeId <= 0L || posSec < 2L) return@LaunchedEffect
                val statusChanged = castStateForSync.status != lastSavedCastStatus
                val episodeChanged = item.episodeId != lastSavedCastEpId
                val movedEnough = kotlin.math.abs(posSec - lastSavedCastPos) >= 5L
                if (!episodeChanged && !statusChanged && !movedEnough) return@LaunchedEffect
                lastSavedCastEpId = item.episodeId
                lastSavedCastPos = posSec
                lastSavedCastStatus = castStateForSync.status
                val markPercent = appState.settingsStore.current.playerMarkSeenPercent.coerceIn(50, 100) / 100.0
                val finished = durSec > 0L && posSec >= (durSec * markPercent).toLong()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        appState.sqlDelight.updateEpisodeProgressById(
                            episodeId = item.episodeId,
                            lastSecondSeen = posSec,
                            totalSeconds = durSec,
                            seen = finished,
                        )
                    }
                }
            }
            if (showGlobalCastDialog) {
                com.animetail.desktop.player.CastPickerAndQueueDialog(
                    onDismiss = { showGlobalCastDialog = false },
                )
            }
        }
    }

    videoPicker?.let { picker ->
        PlayerOverlayDialog(appState, picker)
    }

    if (showShortcutsDialog) {
        KeyboardShortcutsDialog(
            onDismiss = { appState.setShowShortcutsDialog(false) },
        )
    }

    pendingBackupRestore?.let { pending ->
        DropBackupRestoreDialog(
            pending = pending,
            isRestoring = isRestoringBackup,
            onDismiss = { appState.dismissPendingBackupRestore() },
            onConfirm = { options -> appState.confirmPendingBackupRestore(options) },
        )
    }
}

private data class ShellNavItem(
    val label: String,
    val selected: Boolean,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopNavigationRail(
    items: List<ShellNavItem>,
    expanded: Boolean,
    showCollapsedLabels: Boolean,
    shortcutsLabel: String,
    onToggleExpanded: () -> Unit,
    onOpenShortcuts: () -> Unit,
) {
    val railWidth by animateDpAsState(if (expanded) 216.dp else 80.dp)
    val appTitle = stringRes("desktop_app_title", "Animetail")

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxHeight().width(railWidth),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            // Header / Collapse toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (expanded) 6.dp else 0.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            ) {
                if (expanded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = AnimetailLogoVector,
                            contentDescription = appTitle,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = appTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                IconButton(onClick = onToggleExpanded, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Default.Menu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                items.forEach { item ->
                    val interaction = remember { MutableInteractionSource() }
                    val isHovered by interaction.collectIsHoveredAsState()
                    val pillColor by animateColorAsState(
                        when {
                            item.selected -> MaterialTheme.colorScheme.secondaryContainer
                            isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> Color.Transparent
                        },
                    )
                    val contentColor by animateColorAsState(
                        if (item.selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )

                    val itemBody: @Composable () -> Unit = {
                        if (expanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(pillColor)
                                    .hoverable(interaction)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = item.onClick,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (item.badgeCount > 0) {
                                    Badge {
                                        Text(if (item.badgeCount > 99) "99+" else item.badgeCount.toString())
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .hoverable(interaction)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = item.onClick,
                                    )
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(pillColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val icon = if (item.selected) item.selectedIcon else item.unselectedIcon
                                    if (item.badgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(
                                                        if (item.badgeCount >
                                                            99
                                                        ) {
                                                            "99+"
                                                        } else {
                                                            item.badgeCount.toString()
                                                        },
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(icon, contentDescription = item.label, tint = contentColor)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = item.label, tint = contentColor)
                                    }
                                }
                                if (showCollapsedLabels) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (item.selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    if (!expanded) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(item.label) } },
                            state = rememberTooltipState(),
                        ) {
                            itemBody()
                        }
                    } else {
                        itemBody()
                    }
                }
            }

            // Bottom shortcuts trigger
            if (expanded) {
                val interaction = remember { MutableInteractionSource() }
                val isHovered by interaction.collectIsHoveredAsState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isHovered) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                        )
                        .hoverable(interaction)
                        .clickable(interactionSource = interaction, indication = null, onClick = onOpenShortcuts)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = shortcutsLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = shortcutsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(shortcutsLabel) } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onOpenShortcuts) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = shortcutsLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileDropOverlay() {
    val installExtTitle = stringRes("desktop_drop_apk_title", "Install extension")
    val restoreTitle = stringRes("desktop_drop_backup_title", "Restore backup")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 40.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = "$installExtTitle / $restoreTitle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = ".apk ($installExtTitle)  •  .tachibk ($restoreTitle)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class ShortcutItem(
    val keys: List<String>,
    val description: String,
)

@Composable
private fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    val scrollState = rememberScrollState()
    val shortcutsTitle = stringRes("desktop_shortcuts", "Keyboard shortcuts")
    val settingsLabel = stringRes("label_settings", "Settings")
    val backLabel = stringRes("action_bar_up_description", "Navigate up")
    val closeLabel = stringRes("action_close", "Close")
    val installExtLabel = stringRes("desktop_drop_apk_title", "Install extension")
    val restoreBackupLabel = stringRes("desktop_drop_backup_title", "Restore backup")
    val playerLabel = stringRes("label_player", "Player")
    val readerLabel = stringRes("pref_category_reader", "Reader")
    val playLabel = stringRes("action_play", "Play")
    val pauseLabel = stringRes("action_pause", "Pause")
    val fullscreenLabel = stringRes("desktop_fullscreen", "Fullscreen")
    val alwaysOnTopLabel = stringRes("desktop_always_on_top", "Always on top")
    val homeLabel = stringRes("label_home", "Home")
    val moreLabel = stringRes("label_more", "More")

    val navigationShortcuts = listOf(
        ShortcutItem(listOf("Ctrl", "1..7"), "$homeLabel … $moreLabel"),
        ShortcutItem(listOf("Ctrl", ","), settingsLabel),
        ShortcutItem(listOf("Alt", "←"), backLabel),
        ShortcutItem(listOf("F1"), shortcutsTitle),
        ShortcutItem(listOf("Ctrl", "/"), shortcutsTitle),
        ShortcutItem(listOf("Esc"), closeLabel),
    )
    val dragDropShortcuts = listOf(
        ShortcutItem(listOf(".apk"), installExtLabel),
        ShortcutItem(listOf(".tachibk"), restoreBackupLabel),
    )
    val playerShortcuts = listOf(
        ShortcutItem(listOf("Space"), "$playLabel / $pauseLabel"),
        ShortcutItem(listOf("←", "→"), stringRes("pref_player_gestures_summary", "Seeking")),
        ShortcutItem(listOf("↑", "↓"), stringRes("cast_volume", "Volume")),
        ShortcutItem(listOf("M"), stringRes("cast_mute", "Mute")),
        ShortcutItem(listOf("[", "]"), stringRes("playback_speed", "Playback speed")),
        ShortcutItem(listOf("F"), fullscreenLabel),
        ShortcutItem(listOf("P"), alwaysOnTopLabel),
        ShortcutItem(listOf("S"), stringRes("desktop_screenshot_preview", "Screenshot")),
        ShortcutItem(listOf("A"), stringRes("desktop_ab_loop", "A-B Loop")),
        ShortcutItem(listOf("?"), shortcutsTitle),
    )
    val scrollLeftLabel = stringRes("desktop_scroll_left", "Scroll left")
    val scrollRightLabel = stringRes("desktop_scroll_right", "Scroll right")
    val readerShortcuts = listOf(
        ShortcutItem(listOf("←", "→"), "$scrollLeftLabel / $scrollRightLabel"),
        ShortcutItem(listOf("PgUp", "PgDn"), "$scrollLeftLabel / $scrollRightLabel"),
        ShortcutItem(listOf("F"), fullscreenLabel),
        ShortcutItem(listOf("Esc"), closeLabel),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Keyboard, contentDescription = null) },
        title = { Text(shortcutsTitle) },
        text = {
            Box(
                modifier = Modifier
                    .width(520.dp)
                    .heightIn(max = 460.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(end = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ShortcutSection(stringRes("desktop_app_title", "Animetail Desktop"), navigationShortcuts)
                    HorizontalDivider()
                    ShortcutSection("$installExtLabel / $restoreBackupLabel", dragDropShortcuts)
                    HorizontalDivider()
                    ShortcutSection(playerLabel, playerShortcuts)
                    HorizontalDivider()
                    ShortcutSection(readerLabel, readerShortcuts)
                }
                DesktopVerticalScrollbar(scrollState)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(closeLabel)
            }
        },
    )
}

@Composable
private fun ShortcutSection(
    title: String,
    items: List<ShortcutItem>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.keys.forEachIndexed { idx, keyLabel ->
                        if (idx > 0) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = keyLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DropBackupRestoreDialog(
    pending: PendingBackupRestore,
    isRestoring: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (RestoreOptions) -> Unit,
) {
    var options by remember(pending.file.absolutePath) { mutableStateOf(RestoreOptions()) }
    val p = pending.preview
    val animeLabel = stringRes("label_anime", "Anime")
    val mangaLabel = stringRes("label_manga", "Manga")
    val libraryLabel = stringRes("label_library", "Library")
    val categoriesLabel = stringRes("categories", "Categories")
    val episodesLabel = stringRes("episodes", "Episodes")
    val chaptersLabel = stringRes("chapters", "Chapters")
    val trackingLabel = stringRes("track", "Tracking")
    val historyLabel = stringRes("history", "History")
    val reposLabel = stringRes("label_anime_extension_repos", "Extension repos")

    AlertDialog(
        onDismissRequest = { if (!isRestoring) onDismiss() },
        icon = { Icon(Icons.Default.Restore, contentDescription = null) },
        title = { Text(stringRes("desktop_drop_backup_title", "Restore backup")) },
        text = {
            Column(
                modifier = Modifier.width(440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringRes(
                        "desktop_drop_backup_message",
                        "Do you want to restore backup \"%s\"?",
                        pending.file.name,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${p.animeCount} $animeLabel • ${p.mangaCount} $mangaLabel • " +
                        "${p.categoriesCount} $categoriesLabel • ${p.tracksCount} $trackingLabel • " +
                        "${p.historyCount} $historyLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                RestoreOptionCheckbox(
                    label = "$libraryLabel (${p.animeCount + p.mangaCount})",
                    checked = options.libraryEntries,
                    enabled = !isRestoring,
                    onCheckedChange = { options = options.copy(libraryEntries = it) },
                )
                RestoreOptionCheckbox(
                    label = "$categoriesLabel (${p.categoriesCount})",
                    checked = options.categories,
                    enabled = !isRestoring,
                    onCheckedChange = { options = options.copy(categories = it) },
                )
                RestoreOptionCheckbox(
                    label = "$episodesLabel / $chaptersLabel",
                    checked = options.episodesAndChapters,
                    enabled = !isRestoring && options.libraryEntries,
                    onCheckedChange = { options = options.copy(episodesAndChapters = it) },
                )
                RestoreOptionCheckbox(
                    label = "$trackingLabel (${p.tracksCount})",
                    checked = options.tracking,
                    enabled = !isRestoring && options.libraryEntries,
                    onCheckedChange = { options = options.copy(tracking = it) },
                )
                RestoreOptionCheckbox(
                    label = "$historyLabel (${p.historyCount})",
                    checked = options.history,
                    enabled = !isRestoring && options.libraryEntries,
                    onCheckedChange = { options = options.copy(history = it) },
                )
                if (p.reposCount > 0) {
                    RestoreOptionCheckbox(
                        label = "$reposLabel (${p.reposCount})",
                        checked = options.extensionRepos,
                        enabled = !isRestoring,
                        onCheckedChange = { options = options.copy(extensionRepos = it) },
                    )
                }
                if (p.customButtonsCount > 0) {
                    RestoreOptionCheckbox(
                        label = "${stringRes("label_player", "Player")} (${p.customButtonsCount})",
                        checked = options.customButtons,
                        enabled = !isRestoring,
                        onCheckedChange = { options = options.copy(customButtons = it) },
                    )
                }
                RestoreOptionCheckbox(
                    label = stringRes("app_settings", "App settings"),
                    checked = options.appSettings,
                    enabled = !isRestoring,
                    onCheckedChange = { options = options.copy(appSettings = it) },
                )
                if (isRestoring) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isRestoring) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(options) },
                enabled = !isRestoring,
            ) {
                Text(stringRes("action_restore", "Restore"))
            }
        },
    )
}

@Composable
private fun RestoreOptionCheckbox(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun AppLockScreen(onUnlock: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val appTitle = stringRes("desktop_app_title", "Animetail Desktop")
    val unlockTitle = stringRes("unlock_app_title", "Unlock %s", appTitle)
    val requireUnlock = stringRes("lock_with_biometrics", "Require unlock")
    val invalidPinMsg = stringRes("pref_category_security", "Security")
    val pinLabel = stringRes("desktop_pin_label", "PIN")

    fun attemptUnlock() {
        if (onUnlock(pin)) {
            errorText = null
            pin = ""
        } else {
            errorText = "$invalidPinMsg — $pinLabel"
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = AnimetailLogoVector,
                contentDescription = appTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = unlockTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = requireUnlock,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    pin = it
                    errorText = null
                },
                label = { Text(pinLabel) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { attemptUnlock() }),
                modifier = Modifier.width(300.dp),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { attemptUnlock() },
                enabled = pin.isNotBlank(),
                modifier = Modifier.width(300.dp),
            ) {
                Text(unlockTitle)
            }
        }
    }
}
