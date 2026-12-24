package com.animetail.desktop.ui.screens

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionRepoService
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.ListGroupHeader
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.MediaPosterCard
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.components.SourceFilterDialog
import com.animetail.desktop.ui.components.SourcePreferencesDialog
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import com.animetail.desktop.ui.theme.active
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs

private val SOURCE_BADGE_COLORS = listOf(
    Color(0xFF1565C0),
    Color(0xFF2E7D32),
    Color(0xFF6A1B9A),
    Color(0xFFC62828),
    Color(0xFF00695C),
    Color(0xFFEF6C00),
    Color(0xFF283593),
    Color(0xFF4E342E),
)

@Composable
fun BrowseScreen(
    appState: DesktopAppState,
    initialQuery: String = "",
    initialTab: Int = 0,
) {
    val startInGlobalSearch = initialQuery.isNotBlank() || initialTab == 2
    var showGlobalSearch by remember(initialQuery, initialTab) { mutableStateOf(startInGlobalSearch) }
    var selectedTab by remember(initialTab) {
        mutableIntStateOf(
            when (initialTab) {
                3 -> 3
                4 -> 4
                else -> 0
            },
        )
    }
    var globalQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var extensionQuery by remember { mutableStateOf("") }
    var searchTrigger by remember(initialQuery) { mutableIntStateOf(if (initialQuery.isNotBlank()) 1 else 0) }
    var showExtFilterDialog by remember { mutableStateOf(false) }
    var showSourcesFilter by remember { mutableStateOf(false) }
    var showExtReposDialog by remember { mutableStateOf(false) }
    var repoDialogMediaType by remember { mutableStateOf<MediaType?>(null) }
    var showExtMenu by remember { mutableStateOf(false) }
    var extRefreshTrigger by remember { mutableIntStateOf(0) }
    var availableExtLanguages by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeExtDetails by remember { mutableStateOf<Pair<LoadedApkExtension, String?>?>(null) }

    val settings by appState.settingsStore.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    val tabOrder = remember(settings.hideFeed, settings.feedPosition) {
        val base = mutableListOf(0, 1, 3, 4) // Anime src, Manga src, Anime ext, Manga ext
        if (!settings.hideFeed) {
            when (settings.feedPosition.uppercase(Locale.ROOT)) {
                "TOP" -> base.add(0, 2)
                "BEFORE_EXTENSIONS" -> base.add(2, 2)
                "AFTER_EXTENSIONS", "LAST" -> base.add(2)
                else -> base.add(2, 2)
            }
        }
        base.toList()
    }
    LaunchedEffect(tabOrder) {
        if (selectedTab !in tabOrder) selectedTab = tabOrder.firstOrNull() ?: 0
    }
    val selectedTabPos = tabOrder.indexOf(selectedTab).coerceAtLeast(0)

    val isSourcesTab = selectedTab == 0 || selectedTab == 1
    val activeSourcesType = if (selectedTab == 1) MediaType.MANGA else MediaType.ANIME
    val isExtTab = selectedTab == 3 || selectedTab == 4
    val activeExtType = if (selectedTab == 4) MediaType.MANGA else MediaType.ANIME

    Column(modifier = Modifier.fillMaxSize()) {
        val detailsTarget = activeExtDetails
        if (detailsTarget != null) {
            ExtensionDetailsScreen(
                appState = appState,
                ext = detailsTarget.first,
                storeName = detailsTarget.second,
                onUninstall = {
                    appState.extensionManager.uninstallExtension(detailsTarget.first)
                    appState.showMessage(
                        "${strings.getOrDefault("ext_uninstall", "Uninstalled")}: ${detailsTarget.first.name}",
                    )
                    activeExtDetails = null
                },
                onBack = { activeExtDetails = null },
            )
        } else if (showExtReposDialog) {
            ExtensionStoresScreen(
                appState = appState,
                mediaType = repoDialogMediaType ?: activeExtType,
                onRefresh = { extRefreshTrigger++ },
                onBack = {
                    showExtReposDialog = false
                    repoDialogMediaType = null
                },
            )
        } else if (showSourcesFilter) {
            SourcesFilterScreen(
                appState = appState,
                mediaType = activeSourcesType,
                onBack = { showSourcesFilter = false },
            )
        } else if (showExtFilterDialog) {
            ExtensionLanguageFilterScreen(
                appState = appState,
                languages = availableExtLanguages,
                onBack = { showExtFilterDialog = false },
            )
        } else if (showGlobalSearch) {
            GlobalSearchScreen(
                appState = appState,
                query = globalQuery,
                onQueryChange = { globalQuery = it },
                searchTrigger = searchTrigger,
                onBack = { showGlobalSearch = false },
            )
        } else {
            SearchTopAppBar(
                title = stringRes("browse", "Browse"),
                searchQuery = if (isExtTab) extensionQuery else globalQuery,
                onSearchQueryChange = { q ->
                    if (isExtTab) {
                        extensionQuery = q
                    } else {
                        globalQuery = q
                        if (q.isNotBlank()) {
                            showGlobalSearch = true
                            searchTrigger++
                        }
                    }
                },
                searchPlaceholder = if (isExtTab) {
                    stringRes("action_search_hint", "Search…")
                } else {
                    stringRes("action_global_search", "Global search")
                },
                actions = {
                    if (isSourcesTab) {
                        val hasDisabledSources = settings.disabledSourceKeys.any {
                            it.startsWith("${activeSourcesType.name}_")
                        }
                        IconButton(onClick = { appState.push(DesktopRoute.Migration()) }) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = stringRes("label_migration", "Migration"),
                            )
                        }
                        if (settings.sourceFiltering) {
                            IconButton(onClick = { showSourcesFilter = true }) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = stringRes("action_filter", "Filter"),
                                    tint = if (hasDisabledSources) {
                                        MaterialTheme.colorScheme.active
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                    if (isExtTab) {
                        IconButton(onClick = { showExtFilterDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = stringRes("action_filter", "Filter"),
                                tint = if (settings.enabledExtensionLanguages.isNotEmpty()) {
                                    MaterialTheme.colorScheme.active
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        IconButton(onClick = { extRefreshTrigger++ }) {
                            Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                        }
                        Box {
                            IconButton(onClick = { showExtMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringRes("label_more", "More"))
                            }
                            DropdownMenu(
                                expanded = showExtMenu,
                                onDismissRequest = { showExtMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringRes("label_anime_extension_repos", "Anime extension repos")) },
                                    onClick = {
                                        showExtMenu = false
                                        repoDialogMediaType = MediaType.ANIME
                                        showExtReposDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringRes("label_manga_extension_repos", "Manga extension repos")) },
                                    onClick = {
                                        showExtMenu = false
                                        repoDialogMediaType = MediaType.MANGA
                                        showExtReposDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringRes("ext_revoke_trust", "Revoke trusted unknown extensions")) },
                                    onClick = {
                                        showExtMenu = false
                                        val revoked = appState.extensionManager.revokeAllExtensionTrust()
                                        appState.showMessage(
                                            strings.getOrDefault(
                                                "desktop_trust_revoked",
                                                "Revoked trust for %d extension(s)",
                                                revoked,
                                            ),
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringRes("desktop_drop_apk_title", "Install APK…")) },
                                    onClick = {
                                        showExtMenu = false
                                        pickFileAsync(
                                            strings.getOrDefault("desktop_drop_apk_title", "Install extension"),
                                            listOf("apk"),
                                        ) { file ->
                                            if (file != null) {
                                                scope.launch {
                                                    runCatching {
                                                        appState.extensionManager.installLocalApk(file, activeExtType)
                                                    }.onSuccess { loaded ->
                                                        if (loaded.error != null) {
                                                            appState.showMessage(loaded.error)
                                                        } else {
                                                            val count =
                                                                loaded.animeSources.size + loaded.mangaSources.size
                                                            val label = strings.getOrDefault(
                                                                "ext_installed",
                                                                "Installed",
                                                            )
                                                            appState.showMessage(
                                                                "$label: ${loaded.name} ($count)",
                                                            )
                                                        }
                                                    }.onFailure { err ->
                                                        appState.showMessage(
                                                            strings.getOrDefault(
                                                                "desktop_error_generic",
                                                                "Error: %s",
                                                                err.message.orEmpty(),
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (settings.showNsfwExtensions) {
                                                "${stringRes("ext_content_warning_nsfw", "18+")}: ${stringRes("off", "Off")}"
                                            } else {
                                                "${stringRes("ext_content_warning_nsfw", "18+")}: ${stringRes("pref_show_nsfw_source", "Show NSFW sources (18+)")}"
                                            },
                                        )
                                    },
                                    onClick = {
                                        showExtMenu = false
                                        appState.settingsStore.update {
                                            it.copy(showNsfwExtensions = !it.showNsfwExtensions)
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
            )
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabPos,
                edgePadding = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                tabOrder.forEach { tabId ->
                    val label = when (tabId) {
                        0 -> "${stringRes("label_anime", "Anime")} ${stringRes("label_sources", "Sources")}"
                        1 -> "${stringRes("label_manga", "Manga")} ${stringRes("label_sources", "Sources")}"
                        2 -> stringRes("feed", "Feed")
                        3 -> "${stringRes("label_anime", "Anime")} ${stringRes("label_extensions", "Extensions")}"
                        else -> "${stringRes("label_manga", "Manga")} ${stringRes("label_extensions", "Extensions")}"
                    }
                    Tab(
                        selected = selectedTab == tabId,
                        onClick = { selectedTab = tabId },
                        text = {
                            Text(
                                label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> SourcesTab(appState, MediaType.ANIME)

                1 -> SourcesTab(appState, MediaType.MANGA)

                2 -> FeedTab(appState)

                3 -> ExtensionsTab(
                    appState = appState,
                    mediaType = MediaType.ANIME,
                    searchQuery = extensionQuery,
                    refreshTrigger = extRefreshTrigger,
                    onOpenRepos = { showExtReposDialog = true },
                    onOpenDetails = { ext, store -> activeExtDetails = ext to store },
                    onLanguagesAvailable = { availableExtLanguages = it },
                )

                4 -> ExtensionsTab(
                    appState = appState,
                    mediaType = MediaType.MANGA,
                    searchQuery = extensionQuery,
                    refreshTrigger = extRefreshTrigger,
                    onOpenRepos = { showExtReposDialog = true },
                    onOpenDetails = { ext, store -> activeExtDetails = ext to store },
                    onLanguagesAvailable = { availableExtLanguages = it },
                )
            }
        }
    }
}

@Composable
private fun SourcesTab(appState: DesktopAppState, mediaType: MediaType) {
    val sources by appState.extensionManager.sources.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()

    val filtered = remember(sources, mediaType, settings.disabledSourceKeys) {
        sources.filter { src ->
            src.mediaType == mediaType && "${src.mediaType.name}_${src.id}" !in settings.disabledSourceKeys
        }
    }
    val pinnedKeys = settings.pinnedSourceKeys
    val pinned = remember(filtered, pinnedKeys) {
        filtered.filter { "${it.mediaType.name}_${it.id}" in pinnedKeys }.sortedBy { it.name.lowercase() }
    }
    val groupedByLang = remember(filtered, strings.languageTag) {
        filtered
            .groupBy { it.lang.lowercase(Locale.ROOT) }
            .entries
            .sortedBy { (lang, _) ->
                when (lang) {
                    "local" -> "0_local"
                    "all" -> "1_all"
                    else -> "2_$lang"
                }
            }
            .map { (lang, list) ->
                formatLanguageGroupLabel(lang, strings) to list.sortedBy { it.name.lowercase() }
            }
    }

    fun togglePin(source: DesktopSourceDescriptor) {
        val key = "${source.mediaType.name}_${source.id}"
        appState.settingsStore.update { cur ->
            val next = if (key in cur.pinnedSourceKeys) cur.pinnedSourceKeys - key else cur.pinnedSourceKeys + key
            cur.copy(pinnedSourceKeys = next)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            item(key = "downloads_item") {
                DownloadsSourceItemRow(onClick = { appState.push(DesktopRoute.DownloadsLibrary) })
            }

            if (pinned.isNotEmpty()) {
                item(key = "hdr_pinned") {
                    ListGroupHeader(text = stringRes("pinned_sources", "Pinned"))
                }
                items(pinned, key = { "pin_${it.mediaType}_${it.id}" }) { src ->
                    SourceFlatRow(
                        source = src,
                        isPinned = true,
                        showLatestButton = settings.sourceNavigation,
                        onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                        onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                        onTogglePin = { togglePin(src) },
                    )
                }
            }

            groupedByLang.forEach { (groupLabel, groupSources) ->
                item(key = "lang_$groupLabel") {
                    ListGroupHeader(text = groupLabel)
                }
                items(groupSources, key = { "${it.mediaType}_${it.id}" }) { src ->
                    val isPinned = "${src.mediaType.name}_${src.id}" in pinnedKeys
                    SourceFlatRow(
                        source = src,
                        isPinned = isPinned,
                        showLatestButton = settings.sourceNavigation,
                        onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                        onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                        onTogglePin = { togglePin(src) },
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Movie,
                        title = stringRes("source_empty_screen", "No sources found"),
                        subtitle = stringRes(
                            "extensionStoresScreen.emptyLabel",
                            "Install extensions or add local content.",
                        ),
                    )
                }
            }
        }
        DesktopVerticalScrollbar(listState)
    }
}

@Composable
private fun DownloadsSourceItemRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Text(
            text = stringRes("label_downloaded", "Downloads"),
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SourceFlatRow(
    source: DesktopSourceDescriptor,
    isPinned: Boolean,
    showLatestButton: Boolean = true,
    onClick: () -> Unit,
    onOpenLatest: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val strings = LocalStrings.current
    val badgeColor = remember(source.id, source.name) {
        val idx = abs((source.id xor source.name.hashCode().toLong()).toInt()) % SOURCE_BADGE_COLORS.size
        SOURCE_BADGE_COLORS[idx]
    }
    val monogram = remember(source.name) {
        val parts = source.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0][0]}${parts[1][0]}".uppercase(Locale.ROOT)
            source.name.length >= 2 -> source.name.take(2).uppercase(Locale.ROOT)
            else -> source.name.ifBlank { "?" }.uppercase(Locale.ROOT)
        }
    }
    val langDisplay = remember(source.lang, strings.languageTag) {
        formatLanguageGroupLabel(source.lang.lowercase(Locale.ROOT), strings)
    }
    val iconFile = remember(source.iconPath) {
        source.iconPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconFile != null) {
            AsyncImage(
                model = iconFile,
                contentDescription = source.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                if (source.isLocal) {
                    Icon(
                        imageVector = if (source.mediaType == MediaType.ANIME) {
                            Icons.Default.Movie
                        } else {
                            Icons.AutoMirrored.Filled.MenuBook
                        },
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = source.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = langDisplay,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (source.supportsLatest && showLatestButton) {
            TextButton(onClick = onOpenLatest) {
                Text(
                    text = stringRes("latest", "Latest"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (isPinned) {
                    stringRes("action_unpin", "Unpin")
                } else {
                    stringRes("action_pin", "Pin")
                },
                tint = if (isPinned) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA)
                },
            )
        }
    }
}

private fun formatRepoDisplayName(name: String, indexUrl: String, mediaType: MediaType): String =
    if (name.equals("repo", ignoreCase = true) || name.isBlank()) {
        ExtensionRepoService.normalizeRepo(indexUrl, mediaType).name
    } else {
        name
    }

private fun formatLanguageGroupLabel(lang: String, strings: DesktopStrings): String {
    val clean = lang.trim().lowercase(Locale.ROOT)
    return when (clean) {
        "local" -> strings.getOrDefault("label_local", "Local")
        else -> LocaleManager.getSourceLanguageDisplayName(clean, strings)
    }
}

@Composable
private fun FeedTab(appState: DesktopAppState) {
    val dbVersion by appState.db.changes.collectAsState()
    val sources by appState.extensionManager.sources.collectAsState()
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()
    val feedItems = remember(dbVersion) { appState.db.getFeedItems() }
    val resultsByFeedId = remember { mutableStateMapOf<Long, List<MediaEntry>>() }
    var loadingFeed by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun loadAllFeeds() {
        if (feedItems.isEmpty()) return
        scope.launch {
            loadingFeed = true
            feedItems.forEach { item ->
                val src = sources.firstOrNull {
                    it.id == item.sourceId && it.mediaType == item.mediaType
                } ?: return@forEach
                val page = runCatching {
                    if (item.query.isNotBlank()) {
                        appState.extensionManager.search(src, item.query, 1)
                    } else if (src.supportsLatest) {
                        appState.extensionManager.fetchLatest(src, 1)
                    } else {
                        appState.extensionManager.fetchPopular(src, 1)
                    }
                }.getOrNull()
                if (page != null) {
                    resultsByFeedId[item.id] = page.entries
                }
            }
            loadingFeed = false
        }
    }

    LaunchedEffect(feedItems, sources.size) {
        if (feedItems.isNotEmpty() && sources.isNotEmpty()) {
            loadAllFeeds()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${stringRes("feed", "Feed")} (${feedItems.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { loadAllFeeds() }, enabled = !loadingFeed) {
                    Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                }
                Button(onClick = { showAddDialog = true }, enabled = sources.isNotEmpty()) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringRes("action_add", "Add"))
                }
            }
        }

        if (feedItems.isEmpty()) {
            EmptyState(
                icon = Icons.Default.DynamicFeed,
                title = stringRes("feed_tab_empty", "Your feed is empty"),
                subtitle = stringRes("desktop_saved_searches", "Pin sources or saved searches to view them here."),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    itemsIndexed(feedItems, key = { _, it -> it.id }) { idx, item ->
                        val src = sources.firstOrNull {
                            it.id == item.sourceId && it.mediaType == item.mediaType
                        }
                        val entries = resultsByFeedId[item.id].orEmpty()
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = (src?.name ?: "#${item.sourceId}") +
                                            if (item.query.isNotBlank()) "  •  \"${item.query}\"" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (src != null) {
                                        TextButton(
                                            onClick = {
                                                appState.push(
                                                    DesktopRoute.SourceCatalog(src, initialQuery = item.query),
                                                )
                                            },
                                        ) { Text(stringRes("label_more", "More")) }
                                    }
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val ids = feedItems.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx - 1, moved)
                                            appState.db.updateFeedItemOrder(ids)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringRes("action_move_up", "Move up"),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        enabled = idx < feedItems.lastIndex,
                                        onClick = {
                                            val ids = feedItems.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx + 1, moved)
                                            appState.db.updateFeedItemOrder(ids)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringRes("action_move_down", "Move down"),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            appState.db.deleteFeedItem(item.id)
                                            resultsByFeedId.remove(item.id)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringRes("action_delete", "Delete"),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (entries.isEmpty()) {
                                Text(
                                    if (loadingFeed) {
                                        stringRes("loading", "Loading…")
                                    } else {
                                        stringRes("no_results_found", "No results found")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(entries.take(16), key = { "${item.id}_${it.url}" }) { entry ->
                                        MediaPosterCard(
                                            title = entry.effectiveTitle,
                                            thumbnailUrl = entry.effectiveCoverUrl,
                                            mediaType = entry.mediaType,
                                            width = 148.dp,
                                            onClick = { appState.openOrCreateEntry(entry) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }

    if (showAddDialog) {
        AddFeedItemDialog(
            sources = sources,
            onAdd = { src, name, query ->
                appState.db.upsertFeedItem(
                    FeedSavedSearchItem(
                        mediaType = src.mediaType,
                        sourceId = src.id,
                        name = name.ifBlank {
                            if (query.isNotBlank()) "${src.name}: $query" else src.name
                        },
                        query = query.trim(),
                        sortOrder = feedItems.size,
                    ),
                )
                showAddDialog = false
                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun AddFeedItemDialog(
    sources: List<DesktopSourceDescriptor>,
    onAdd: (DesktopSourceDescriptor, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(sources.firstOrNull()) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringRes("action_add", "Add")} — ${stringRes("feed", "Feed")}") },
        text = {
            Column(modifier = Modifier.width(440.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringRes("label_sources", "Sources"), style = MaterialTheme.typography.labelLarge)
                Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(sources, key = { "${it.mediaType}_${it.id}" }) { src ->
                            val active = selected?.id == src.id && selected?.mediaType == src.mediaType
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier.fillMaxWidth().clickable { selected = src },
                            ) {
                                Text(
                                    text = "${src.name} (${src.mediaType.name} · ${src.lang.uppercase()})",
                                    modifier = Modifier.padding(10.dp),
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringRes("name", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringRes("action_search", "Search")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { selected?.let { onAdd(it, name, query) } },
                enabled = selected != null,
            ) { Text(stringRes("action_add", "Add")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) } },
    )
}

private sealed interface GlobalSourceResult {
    data object Loading : GlobalSourceResult
    data class Success(val items: List<MediaEntry>) : GlobalSourceResult
    data class Error(val message: String) : GlobalSourceResult
}

private enum class GlobalSourceScope {
    PINNED_ONLY,
    ALL,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlobalSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val sources by appState.extensionManager.sources.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()

    var sourceScope by remember(settings.globalSearchPinnedOnly) {
        mutableStateOf(
            if (settings.globalSearchPinnedOnly) GlobalSourceScope.PINNED_ONLY else GlobalSourceScope.ALL,
        )
    }
    var onlyHasResults by remember { mutableStateOf(false) }
    var mediaFilter by remember { mutableStateOf<MediaType?>(null) }
    var activeQuery by remember { mutableStateOf(query.trim()) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val sourceResults = remember { mutableStateMapOf<String, GlobalSourceResult>() }
    var targetOrder by remember { mutableStateOf<List<DesktopSourceDescriptor>>(emptyList()) }

    val favoriteKeys = remember(dbVersion) {
        appState.db.getLibraryEntries().mapTo(hashSetOf()) { Triple(it.mediaType, it.sourceId, it.url) }
    }

    fun sourceKey(src: DesktopSourceDescriptor): String = "${src.mediaType.name}_${src.id}"

    fun runSearch(rawQuery: String = query) {
        val q = rawQuery.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        activeQuery = q
        sourceResults.clear()

        val enabledSources = sources.filter { src ->
            sourceKey(src) !in settings.disabledSourceKeys &&
                (mediaFilter == null || src.mediaType == mediaFilter) &&
                (sourceScope == GlobalSourceScope.ALL || sourceKey(src) in settings.pinnedSourceKeys)
        }.sortedWith(
            compareBy(
                { if (sourceKey(it) in settings.pinnedSourceKeys) 0 else 1 },
                { it.lang.lowercase(Locale.ROOT) },
                { it.name.lowercase(Locale.ROOT) },
            ),
        )

        targetOrder = enabledSources
        progressDone = 0
        progressTotal = enabledSources.size
        enabledSources.forEach { src -> sourceResults[sourceKey(src)] = GlobalSourceResult.Loading }

        if (enabledSources.isEmpty()) return

        searchJob = scope.launch {
            val semaphore = Semaphore(6)
            enabledSources.map { src ->
                async {
                    val result = semaphore.withPermit {
                        runCatching {
                            appState.extensionManager.search(src, q, 1).entries
                        }.fold(
                            onSuccess = { GlobalSourceResult.Success(it) },
                            onFailure = { err ->
                                GlobalSourceResult.Error(
                                    err.message ?: strings.getOrDefault("unknown_error", "Unknown error"),
                                )
                            },
                        )
                    }
                    sourceResults[sourceKey(src)] = result
                    progressDone++
                }
            }.awaitAll()
        }
    }

    LaunchedEffect(searchTrigger) {
        if (searchTrigger > 0 && query.isNotBlank()) {
            delay(300)
            runSearch(query)
        }
    }

    val visibleSources = remember(targetOrder, sourceResults.size, progressDone, onlyHasResults) {
        if (!onlyHasResults) {
            targetOrder
        } else {
            targetOrder.filter { src ->
                val res = sourceResults[sourceKey(src)]
                res is GlobalSourceResult.Success && res.items.isNotEmpty()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            SearchTopAppBar(
                title = stringRes("action_global_search", "Global search"),
                initialSearchExpanded = true,
                searchQuery = query,
                onSearchQueryChange = onQueryChange,
                onSearchSubmit = { runSearch(it) },
                onCloseSearch = onBack,
                searchPlaceholder = stringRes("action_search_hint", "Search…"),
            )
            if (progressTotal > 0 && progressDone in 1 until progressTotal) {
                LinearProgressIndicator(
                    progress = { progressDone.toFloat() / progressTotal.toFloat() },
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = sourceScope == GlobalSourceScope.PINNED_ONLY,
                onClick = { sourceScope = GlobalSourceScope.PINNED_ONLY },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringRes("pinned_sources", "Pinned")) },
            )
            FilterChip(
                selected = sourceScope == GlobalSourceScope.ALL,
                onClick = { sourceScope = GlobalSourceScope.ALL },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.DoneAll,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringRes("all", "All")) },
            )
            VerticalDivider(modifier = Modifier.height(24.dp))
            FilterChip(
                selected = onlyHasResults,
                onClick = { onlyHasResults = !onlyHasResults },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringRes("has_results", "Has results")) },
            )
            VerticalDivider(modifier = Modifier.height(24.dp))
            FilterChip(
                selected = mediaFilter == MediaType.ANIME,
                onClick = {
                    mediaFilter = if (mediaFilter == MediaType.ANIME) null else MediaType.ANIME
                },
                label = { Text(stringRes("label_anime", "Anime")) },
            )
            FilterChip(
                selected = mediaFilter == MediaType.MANGA,
                onClick = {
                    mediaFilter = if (mediaFilter == MediaType.MANGA) null else MediaType.MANGA
                },
                label = { Text(stringRes("label_manga", "Manga")) },
            )
        }
        HorizontalDivider()

        when {
            targetOrder.isEmpty() && activeQuery.isBlank() -> EmptyState(
                icon = Icons.Default.Search,
                title = stringRes("action_global_search", "Global search"),
                subtitle = stringRes("action_search_hint", "Search…"),
            )

            targetOrder.isEmpty() -> EmptyState(
                icon = Icons.Default.Search,
                title = stringRes("source_empty_screen", "No sources selected"),
                subtitle = stringRes("no_pinned_sources", "Pin sources or choose All."),
            )

            visibleSources.isEmpty() && progressDone >= progressTotal -> EmptyState(
                icon = Icons.Default.Search,
                title = stringRes("no_results_found", "No results found"),
                subtitle = "\"$activeQuery\"",
            )

            else -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(visibleSources, key = { sourceKey(it) }) { src ->
                        val result = sourceResults[sourceKey(src)] ?: GlobalSourceResult.Loading
                        val langLabel = formatLanguageGroupLabel(src.lang, strings)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        appState.push(DesktopRoute.SourceCatalog(src, initialQuery = activeQuery))
                                    }
                                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = src.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = langLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        appState.push(DesktopRoute.SourceCatalog(src, initialQuery = activeQuery))
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = src.name,
                                    )
                                }
                            }

                            when (result) {
                                GlobalSourceResult.Loading -> Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp).align(Alignment.Center),
                                        strokeWidth = 2.dp,
                                    )
                                }

                                is GlobalSourceResult.Error -> Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = result.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }

                                is GlobalSourceResult.Success -> if (result.items.isEmpty()) {
                                    Text(
                                        text = stringRes("no_results_found", "No results found"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val hideGlobalItems = result.items.filter { entry ->
                                            val isFav = Triple(entry.mediaType, entry.sourceId, entry.url) in favoriteKeys
                                            val hideFlag = settings.hideInLibraryItems ||
                                                if (entry.mediaType == MediaType.ANIME) {
                                                    settings.hideInAnimeLibraryItems
                                                } else {
                                                    settings.hideInMangaLibraryItems
                                                }
                                            !(hideFlag && isFav)
                                        }
                                        items(hideGlobalItems, key = { "${src.id}_${it.url}" }) { entry ->
                                            val key = Triple(entry.mediaType, entry.sourceId, entry.url)
                                            val isFav = key in favoriteKeys
                                            GlobalSearchCard(
                                                title = entry.title,
                                                coverUrl = entry.thumbnailUrl,
                                                isFavorite = isFav,
                                                onClick = { appState.openOrCreateEntry(entry) },
                                                onLongClick = {
                                                    val persistedId = appState.db.upsertEntry(entry)
                                                    val nextFav = !isFav
                                                    appState.db.setFavorite(persistedId, nextFav)
                                                    appState.showMessage(
                                                        if (nextFav) {
                                                            "${entry.title} — " +
                                                                strings.getOrDefault("in_library", "In library")
                                                        } else {
                                                            "${entry.title} — " +
                                                                strings.getOrDefault("action_delete", "Removed")
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlobalSearchCard(
    title: String,
    coverUrl: String?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ItemCoverBook(
                url = coverUrl,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isFavorite) DISABLED_ALPHA else 1f),
            )
            if (isFavorite) {
                BadgeGroup(modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                    BadgeIconBox(
                        icon = Icons.Default.CollectionsBookmark,
                        color = MaterialTheme.colorScheme.secondary,
                        iconColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtensionsTab(
    appState: DesktopAppState,
    mediaType: MediaType,
    searchQuery: String,
    refreshTrigger: Int,
    onOpenRepos: () -> Unit,
    onOpenDetails: (LoadedApkExtension, String?) -> Unit,
    onLanguagesAvailable: (List<String>) -> Unit,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val allInstalled by appState.extensionManager.loadedExtensions.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()

    val repos = remember(dbVersion, mediaType) {
        appState.db.getExtensionRepos().filter { it.mediaType == mediaType }
    }
    val installed = remember(allInstalled, mediaType) {
        allInstalled.filter { it.mediaType == mediaType }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    var remoteList by remember(mediaType) { mutableStateOf<List<RemoteExtensionWithRepo>>(emptyList()) }
    var loadingRepos by remember { mutableStateOf(false) }
    var busyPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }

    val installedByPkg = remember(installed) {
        installed.associateBy { it.pkgName }
    }
    val remoteByPkg = remember(remoteList) {
        remoteList.associateBy { it.entry.pkg }
    }

    fun refreshRepos() {
        if (repos.none { it.enabled }) {
            remoteList = emptyList()
            return
        }
        scope.launch {
            loadingRepos = true
            val all = mutableListOf<RemoteExtensionWithRepo>()
            repos.filter { it.enabled }.forEach { repo ->
                runCatching {
                    all.addAll(appState.extensionManager.repoService.fetchRepoExtensions(repo))
                }.onFailure { err ->
                    appState.showMessage("Repo ${repo.name}: ${err.message}")
                }
            }
            remoteList = all
            loadingRepos = false
        }
    }

    LaunchedEffect(mediaType, repos.size, refreshTrigger) {
        refreshRepos()
    }

    val allLangs = remember(remoteList, installed) {
        val fromRemote = remoteList.map { it.entry.lang.lowercase(Locale.ROOT) }
        val fromInstalled = installed.mapNotNull { ext ->
            val src = ext.animeSources.firstOrNull()?.lang ?: ext.mangaSources.firstOrNull()?.lang
            src?.lowercase(Locale.ROOT)
        }
        (fromRemote + fromInstalled).filter { it.isNotBlank() }.distinct().sorted()
    }
    LaunchedEffect(allLangs) {
        onLanguagesAvailable(allLangs)
    }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val enabledLangs = settings.enabledExtensionLanguages

    fun matchesLang(lang: String): Boolean =
        enabledLangs.isEmpty() || lang.lowercase(Locale.ROOT) in enabledLangs

    val updates = remember(installed, remoteList, q) {
        remoteList.filter { rem ->
            val ext = installedByPkg[rem.entry.pkg] ?: return@filter false
            rem.entry.code > ext.versionCode &&
                (q.isEmpty() || rem.entry.name.lowercase(Locale.ROOT).contains(q))
        }
    }
    val updatePkgs = remember(updates) { updates.mapTo(hashSetOf()) { it.entry.pkg } }

    val installedShown = remember(
        installed,
        updatePkgs,
        q,
        settings.showNsfwExtensions,
        settings.allowedContentWarnings,
        settings.applyContentWarningsToInstalled,
    ) {
        val cw = settings.allowedContentWarnings.map { it.uppercase(Locale.ROOT) }.toSet()
        installed.filter { ext ->
            val cwOk = if (!settings.applyContentWarningsToInstalled || cw.isEmpty()) {
                true
            } else if (ext.nsfw) {
                "NSFW" in cw || "18+" in cw
            } else {
                "SAFE" in cw || "ALL" in cw
            }
            ext.pkgName !in updatePkgs &&
                cwOk &&
                (q.isEmpty() || ext.name.lowercase(Locale.ROOT).contains(q) || ext.pkgName.lowercase().contains(q))
        }
    }

    val availableGrouped = remember(
        remoteList,
        installedByPkg,
        settings.showNsfwExtensions,
        settings.allowedContentWarnings,
        enabledLangs,
        q,
        strings.languageTag,
    ) {
        val cw = settings.allowedContentWarnings.map { it.uppercase(Locale.ROOT) }.toSet()
        remoteList
            .filter { item ->
                val isNsfw = item.entry.nsfw != 0
                val nsfwAllowed = if (cw.isNotEmpty()) {
                    if (isNsfw) "NSFW" in cw || "18+" in cw else "SAFE" in cw || "ALL" in cw
                } else {
                    settings.showNsfwExtensions || !isNsfw
                }
                item.entry.pkg !in installedByPkg &&
                    nsfwAllowed &&
                    matchesLang(item.entry.lang) &&
                    (
                        q.isEmpty() ||
                            item.entry.name.lowercase(Locale.ROOT).contains(q) ||
                            item.entry.lang.lowercase(Locale.ROOT).contains(q)
                        )
            }
            .groupBy { it.entry.lang.lowercase(Locale.ROOT) }
            .entries
            .sortedBy { (lang, _) ->
                when (lang) {
                    "all" -> "0_all"
                    "en" -> "1_en"
                    "es" -> "2_es"
                    else -> "3_$lang"
                }
            }
            .map { (lang, list) ->
                formatLanguageGroupLabel(lang, strings) to list.sortedBy { it.entry.name.lowercase(Locale.ROOT) }
            }
    }

    fun installRemote(remote: RemoteExtensionWithRepo) {
        scope.launch {
            busyPkgs = busyPkgs + remote.entry.pkg
            runCatching {
                val res = appState.extensionManager.installRemoteExtension(remote)
                if (res.error != null) {
                    appState.showMessage(res.error)
                } else {
                    appState.showMessage("${strings.getOrDefault("ext_installed", "Installed")}: ${res.name}")
                }
            }.onFailure { err ->
                appState.showMessage(
                    strings.getOrDefault("desktop_error_generic", "Error: %s", err.message.orEmpty()),
                )
            }
            busyPkgs = busyPkgs - remote.entry.pkg
        }
    }

    when {
        loadingRepos && installed.isEmpty() && remoteList.isEmpty() -> {
            LoadingState()
        }

        installed.isEmpty() && remoteList.isEmpty() -> {
            EmptyState(
                title = if (q.isNotEmpty()) {
                    stringRes("no_results_found", "No results found")
                } else {
                    stringRes("extensionStoresScreen.emptyLabel", "No extension stores added yet")
                },
                subtitle = stringRes("extensionStores", "Add an extension store or install a local APK."),
                action = {
                    Button(onClick = onOpenRepos) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("extensionStores", "Extension stores"))
                    }
                },
            )
        }

        else -> {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                ) {
                    if (updates.isNotEmpty()) {
                        item(key = "hdr_updates") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${stringRes("ext_updates_pending", "Updates pending")} (${updates.size})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { updates.forEach { installRemote(it) } },
                                ) {
                                    Text(stringRes("ext_update_all", "Update all"))
                                }
                            }
                        }
                        items(updates, key = { "upd_${it.repo.id}_${it.entry.pkg}" }) { remote ->
                            val ext = installedByPkg[remote.entry.pkg]
                            val isBusy = remote.entry.pkg in busyPkgs
                            val storeLabel = formatRepoDisplayName(remote.repo.name, remote.repo.indexUrl, mediaType)
                            ExtensionFlatRow(
                                name = remote.entry.name,
                                storeName = storeLabel,
                                version = remote.entry.version,
                                lang = remote.entry.lang,
                                nsfw = remote.entry.nsfw == 1,
                                iconFile = ext?.iconPath?.let { File(it) }?.takeIf { it.exists() },
                                iconUrl = remote.iconUrl,
                                errorText = ext?.error,
                                isInstalled = true,
                                isBusy = isBusy,
                                onRowClick = {
                                    if (ext != null) onOpenDetails(ext, storeLabel) else installRemote(remote)
                                },
                                onActionClick = { installRemote(remote) },
                            )
                        }
                    }

                    if (installedShown.isNotEmpty()) {
                        item(key = "hdr_installed") {
                            ListGroupHeader(stringRes("ext_installed", "Installed"))
                        }
                        items(installedShown, key = { "inst_${it.mediaType}_${it.pkgName}" }) { ext ->
                            val remote = remoteByPkg[ext.pkgName]
                            val storeLabel = remote?.let {
                                formatRepoDisplayName(it.repo.name, it.repo.indexUrl, mediaType)
                            }
                            val lang = ext.animeSources.firstOrNull()?.lang
                                ?: ext.mangaSources.firstOrNull()?.lang
                                ?: remote?.entry?.lang
                                ?: ""
                            ExtensionFlatRow(
                                name = ext.name,
                                storeName = storeLabel,
                                version = ext.versionName,
                                lang = lang,
                                nsfw = ext.nsfw,
                                iconFile = ext.iconPath?.let { File(it) }?.takeIf { it.exists() },
                                iconUrl = remote?.iconUrl,
                                errorText = ext.error,
                                isInstalled = true,
                                isBusy = ext.pkgName in busyPkgs,
                                onRowClick = { onOpenDetails(ext, storeLabel) },
                                onActionClick = { onOpenDetails(ext, storeLabel) },
                            )
                        }
                    }

                    availableGrouped.forEach { (langLabel, itemsForLang) ->
                        item(key = "hdr_lang_$langLabel") {
                            ListGroupHeader(langLabel)
                        }
                        items(itemsForLang, key = { "rem_${it.repo.id}_${it.entry.pkg}" }) { remote ->
                            val storeLabel = formatRepoDisplayName(remote.repo.name, remote.repo.indexUrl, mediaType)
                            ExtensionFlatRow(
                                name = remote.entry.name,
                                storeName = storeLabel,
                                version = remote.entry.version,
                                lang = null,
                                nsfw = remote.entry.nsfw == 1,
                                iconFile = null,
                                iconUrl = remote.iconUrl,
                                errorText = null,
                                isInstalled = false,
                                isBusy = remote.entry.pkg in busyPkgs,
                                onRowClick = { installRemote(remote) },
                                onActionClick = { installRemote(remote) },
                            )
                        }
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtensionFlatRow(
    name: String,
    storeName: String?,
    version: String,
    lang: String?,
    nsfw: Boolean,
    iconFile: File?,
    iconUrl: String?,
    errorText: String?,
    isInstalled: Boolean,
    isBusy: Boolean,
    onRowClick: () -> Unit,
    onActionClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val badgeColor = remember(name) {
        SOURCE_BADGE_COLORS[abs(name.hashCode()) % SOURCE_BADGE_COLORS.size]
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(48.dp), strokeWidth = 2.dp)
            }
            val iconModifier = Modifier
                .size(if (isBusy) 32.dp else 48.dp)
                .clip(RoundedCornerShape(8.dp))
            when {
                iconFile != null -> AsyncImage(
                    model = iconFile,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = iconModifier,
                )

                !iconUrl.isNullOrBlank() -> AsyncImage(
                    model = iconUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = iconModifier,
                )

                else -> Box(
                    modifier = iconModifier.background(badgeColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = name.take(2).uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!storeName.isNullOrBlank()) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val facts = listOfNotNull(
                    lang?.takeIf { it.isNotBlank() }?.let {
                        formatLanguageGroupLabel(it.lowercase(Locale.ROOT), strings)
                    },
                    version.takeIf { it.isNotBlank() }?.let { "v$it" },
                )
                if (facts.isNotEmpty()) {
                    Text(
                        text = facts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (nsfw) {
                    ExtensionPill(text = "18+", color = MaterialTheme.colorScheme.error)
                }
                if (!errorText.isNullOrBlank()) {
                    ExtensionPill(
                        text = stringRes("ext_not_loaded_dialog", "Error"),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        val tonalColors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
        if (isInstalled) {
            FilledTonalIconButton(onClick = onActionClick, colors = tonalColors) {
                Icon(Icons.Default.Settings, contentDescription = stringRes("action_settings", "Settings"))
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.height(36.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(enabled = !isBusy, onClick = onActionClick)
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = stringRes("ext_install", "Install"),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionPill(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .background(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtensionDetailsScreen(
    appState: DesktopAppState,
    ext: LoadedApkExtension,
    storeName: String?,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
) {
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current
    val prefsContext = remember { Injekt.get<Context>() }
    val listState = rememberLazyListState()
    var prefsSourceId by remember { mutableStateOf<Long?>(null) }
    var showOverflow by remember { mutableStateOf(false) }

    val iconFile = remember(ext.iconPath) {
        ext.iconPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    val lang = ext.animeSources.firstOrNull()?.lang ?: ext.mangaSources.firstOrNull()?.lang ?: "all"
    val isIncognito = ext.pkgName in settings.incognitoExtensionPkgs
    val sourceItems = remember(ext) {
        ext.animeSources.map { Triple(it.id, it.name, it.lang) } +
            ext.mangaSources.map { Triple(it.id, it.name, it.lang) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringRes("label_extension_info", "Extension info")) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringRes("action_webview_back", "Back"),
                    )
                }
            },
            actions = {
                Box {
                    IconButton(onClick = { showOverflow = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringRes("label_more", "More"))
                    }
                    DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                        DropdownMenuItem(
                            text = { Text(stringRes("action_enable_all", "Enable all")) },
                            onClick = {
                                showOverflow = false
                                val keys = sourceItems.map { "${ext.mediaType.name}_${it.first}" }.toSet()
                                appState.settingsStore.update { cur ->
                                    cur.copy(disabledSourceKeys = cur.disabledSourceKeys - keys)
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_disable_all", "Disable all")) },
                            onClick = {
                                showOverflow = false
                                val keys = sourceItems.map { "${ext.mediaType.name}_${it.first}" }.toSet()
                                appState.settingsStore.update { cur ->
                                    cur.copy(disabledSourceKeys = cur.disabledSourceKeys + keys)
                                }
                            },
                        )
                    }
                }
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (iconFile != null) {
                            AsyncImage(
                                model = iconFile,
                                contentDescription = ext.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(112.dp).clip(RoundedCornerShape(16.dp)),
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                        Text(
                            text = ext.name,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = ext.pkgName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    runCatching {
                                        Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                            StringSelection(ext.pkgName),
                                            null,
                                        )
                                        appState.showMessage(
                                            strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                        if (!storeName.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = storeName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ext.versionName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringRes("ext_info_version", "Version"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            )
                        }
                        VerticalDivider(modifier = Modifier.height(24.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                formatLanguageGroupLabel(lang.lowercase(), strings),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                stringRes("ext_info_language", "Language"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            )
                        }
                        if (ext.nsfw) {
                            VerticalDivider(modifier = Modifier.height(24.dp))
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    stringRes("ext_content_warning_nsfw", "18+"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (!ext.error.isNullOrBlank()) {
                        Text(
                            text = ext.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        )
                    }

                    val trustedPkgs by appState.extensionManager.trustedPkgs.collectAsState()
                    val isTrusted = ext.pkgName in trustedPkgs
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isTrusted) {
                                    appState.extensionManager.untrustExtension(ext.pkgName)
                                } else {
                                    appState.extensionManager.trustExtension(ext.pkgName)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                if (isTrusted) {
                                    stringRes("desktop_ext_trusted", "Trusted")
                                } else {
                                    stringRes("ext_trust", "Trust")
                                },
                            )
                        }
                        OutlinedButton(onClick = onUninstall, modifier = Modifier.weight(1f)) {
                            Text(stringRes("ext_uninstall", "Uninstall"))
                        }
                    }

                    SwitchPreferenceWidget(
                        title = stringRes("pref_incognito_mode", "Incognito mode"),
                        subtitle = stringRes("pref_incognito_mode_summary", "Pauses history for this extension"),
                        checked = isIncognito,
                        onCheckedChanged = { checked ->
                            appState.settingsStore.update { cur ->
                                val next = if (checked) {
                                    cur.incognitoExtensionPkgs + ext.pkgName
                                } else {
                                    cur.incognitoExtensionPkgs - ext.pkgName
                                }
                                cur.copy(incognitoExtensionPkgs = next)
                            }
                        },
                    )
                    HorizontalDivider()
                }

                items(sourceItems, key = { it.first }) { (srcId, srcName, srcLang) ->
                    val srcKey = "${ext.mediaType.name}_$srcId"
                    val enabled = srcKey !in settings.disabledSourceKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                appState.settingsStore.update { cur ->
                                    val next = if (!enabled) {
                                        cur.disabledSourceKeys - srcKey
                                    } else {
                                        cur.disabledSourceKeys + srcKey
                                    }
                                    cur.copy(disabledSourceKeys = next)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(srcName, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                formatLanguageGroupLabel(srcLang.lowercase(), strings),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { prefsSourceId = srcId },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = stringRes("action_settings", "Settings"))
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = enabled, onCheckedChange = null)
                    }
                }
            }
            DesktopVerticalScrollbar(listState)
        }
    }

    prefsSourceId?.let { srcId ->
        val name = sourceItems.firstOrNull { it.first == srcId }?.second ?: ext.name
        SourcePreferencesDialog(
            sourceName = name,
            animeSource = appState.extensionManager.getAnimeSource(srcId),
            mangaSource = appState.extensionManager.getMangaSource(srcId),
            prefsContext = prefsContext,
            appState = appState,
            onDismiss = { prefsSourceId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtensionStoresScreen(
    appState: DesktopAppState,
    mediaType: MediaType,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()
    val repos = remember(dbVersion, mediaType) {
        appState.db.getExtensionRepos().filter { it.mediaType == mediaType }
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<com.animetail.desktop.data.ExtensionRepo?>(null) }
    var repoUrlInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringRes("extensionStores", "Extension stores")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringRes("action_webview_back", "Back"),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                    }
                },
            )
            if (repos.isEmpty()) {
                EmptyState(
                    title = stringRes("extensionStoresScreen.emptyLabel", "You haven't added an extension store yet"),
                    subtitle = stringRes("extensionStoresScreen.addStoreInput.inputLabel", "Store index URL"),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(repos, key = { it.id }) { repo ->
                            val isDisabled = !repo.enabled
                            val displayName = remember(repo.name, repo.indexUrl) {
                                if (repo.name.equals("repo", ignoreCase = true)) {
                                    ExtensionRepoService.normalizeRepo(repo.indexUrl, mediaType).name
                                } else {
                                    repo.name
                                }
                            }
                            val websiteUrl = remember(repo.indexUrl) {
                                val m = Regex("""https?://raw\.githubusercontent\.com/([^/]+)/([^/]+)/.+""")
                                    .find(repo.indexUrl)
                                if (m != null) {
                                    "https://github.com/${m.groupValues[1]}/${m.groupValues[2]}"
                                } else {
                                    repo.baseUrl
                                }
                            }
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                MaterialTheme.colorScheme.secondaryContainer.copy(
                                                    alpha = if (isDisabled) 0.4f else 1f,
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = displayName.take(2).uppercase(Locale.ROOT),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                                alpha = if (isDisabled) 0.5f else 1f,
                                            ),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, top = 14.dp, end = 16.dp),
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface.copy(
                                                    alpha = if (isDisabled) 0.6f else 1f,
                                                ),
                                                textDecoration = if (isDisabled) TextDecoration.LineThrough else null,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = repo.indexUrl,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                    alpha = if (isDisabled) 0.5f else 1f,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            IconButton(onClick = { openUrlInBrowser(websiteUrl) }) {
                                                Icon(
                                                    Icons.Default.Public,
                                                    contentDescription = stringRes(
                                                        "action_open_in_browser",
                                                        "Open in browser",
                                                    ),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    runCatching {
                                                        val clip = StringSelection(repo.indexUrl)
                                                        Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                                            clip,
                                                            null,
                                                        )
                                                        appState.showMessage(
                                                            strings.getOrDefault("action_copy_link", "Link copied"),
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Default.ContentCopy,
                                                    contentDescription = stringRes("action_copy_link", "Copy link"),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    appState.db.setRepoEnabled(repo.id, isDisabled)
                                                    onRefresh()
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (isDisabled) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = if (isDisabled) {
                                                        stringRes("action_enable_all", "Enable")
                                                    } else {
                                                        stringRes("action_disable_all", "Disable")
                                                    },
                                                )
                                            }
                                            IconButton(onClick = { deleteTarget = repo }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = stringRes("action_delete", "Delete"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(stringRes("action_add", "Add")) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringRes("extensionStoresScreen.addStore.title", "Add extension store")) },
            text = {
                OutlinedTextField(
                    value = repoUrlInput,
                    onValueChange = { repoUrlInput = it },
                    label = { Text(stringRes("extensionStoresScreen.addStoreInput.inputLabel", "Store index URL")) },
                    placeholder = { Text("https://.../index.min.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (repoUrlInput.isNotBlank()) {
                            val normalized = ExtensionRepoService.normalizeRepo(repoUrlInput, mediaType)
                            appState.db.upsertExtensionRepo(normalized)
                            repoUrlInput = ""
                            showCreateDialog = false
                            onRefresh()
                        }
                    },
                ) { Text(stringRes("action_add", "Add")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }

    deleteTarget?.let { repo ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringRes("extensionStoresScreen.deleteStore.title", "Remove extension store")) },
            text = {
                Text(
                    stringRes(
                        "extensionStoresScreen.deleteStore.body",
                        "Remove \"%1\$s\" (%2\$s)?",
                        repo.name,
                        repo.indexUrl,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        appState.db.deleteExtensionRepo(repo.id)
                        deleteTarget = null
                        onRefresh()
                    },
                ) { Text(stringRes("action_delete", "Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }
}

@Composable
private fun SourcesFilterScreen(
    appState: DesktopAppState,
    mediaType: MediaType,
    onBack: () -> Unit,
) {
    val sources by appState.extensionManager.sources.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val expandedLangs = remember { mutableStateMapOf<String, Boolean>() }
    val listState = rememberLazyListState()

    val mediaSources = remember(sources, mediaType) {
        sources.filter { it.mediaType == mediaType }
    }
    val hasDisabled = remember(settings.disabledSourceKeys, mediaType) {
        settings.disabledSourceKeys.any { it.startsWith("${mediaType.name}_") }
    }

    val groupedByLang = remember(mediaSources, query, strings.languageTag) {
        val q = query.trim().lowercase(strings.locale)
        mediaSources
            .groupBy { it.lang.lowercase(Locale.ROOT) }
            .entries
            .mapNotNull { (lang, list) ->
                val label = LocaleManager.getSourceLanguageDisplayName(lang, strings)
                val sortedList = list.sortedBy { it.name.lowercase(strings.locale) }
                if (q.isEmpty()) {
                    Triple(lang, label, sortedList)
                } else {
                    val langMatches = label.lowercase(strings.locale).contains(q) || lang.contains(q)
                    val matchingSources = if (langMatches) {
                        sortedList
                    } else {
                        sortedList.filter { it.name.lowercase(strings.locale).contains(q) }
                    }
                    if (matchingSources.isNotEmpty()) Triple(lang, label, matchingSources) else null
                }
            }
            .sortedWith(
                compareBy(
                    {
                        when (it.first) {
                            "local" -> 0
                            "all" -> 1
                            else -> 2
                        }
                    },
                    { it.second.lowercase(strings.locale) },
                ),
            )
    }

    val screenTitle = if (mediaType == MediaType.ANIME) {
        "${stringRes("label_anime", "Anime")} ${stringRes("label_sources", "Sources")}"
    } else {
        "${stringRes("label_manga", "Manga")} ${stringRes("label_sources", "Sources")}"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopAppBar(
            title = screenTitle,
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringRes("action_webview_back", "Back"),
                    )
                }
            },
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = stringRes("action_search_hint", "Search…"),
            actions = {
                if (hasDisabled) {
                    TextButton(
                        onClick = {
                            val prefix = "${mediaType.name}_"
                            appState.settingsStore.update { cur ->
                                cur.copy(
                                    disabledSourceKeys = cur.disabledSourceKeys
                                        .filterNot { it.startsWith(prefix) }
                                        .toSet(),
                                )
                            }
                        },
                    ) {
                        Text(stringRes("action_enable_all", "Enable all"))
                    }
                }
            },
        )
        HorizontalDivider()
        if (groupedByLang.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Movie,
                title = stringRes("source_empty_screen", "No sources found"),
                subtitle = stringRes("no_results_found", "No results found"),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    groupedByLang.forEach { (lang, langLabel, langSources) ->
                        val allKeys = langSources.map { "${it.mediaType.name}_${it.id}" }.toSet()
                        val enabledCount = langSources.count {
                            "${it.mediaType.name}_${it.id}" !in settings.disabledSourceKeys
                        }
                        val langEnabled = enabledCount > 0
                        val isExpanded = query.isNotBlank() || (expandedLangs[lang] == true)

                        item(key = "src_filter_lang_$lang") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedLangs[lang] = !isExpanded }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) {
                                        Icons.Default.ExpandLess
                                    } else {
                                        Icons.Default.ExpandMore
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = langLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "$enabledCount / ${langSources.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = langEnabled,
                                    onCheckedChange = { checked ->
                                        appState.settingsStore.update { cur ->
                                            val next = if (checked) {
                                                cur.disabledSourceKeys - allKeys
                                            } else {
                                                cur.disabledSourceKeys + allKeys
                                            }
                                            cur.copy(disabledSourceKeys = next)
                                        }
                                    },
                                )
                            }
                        }

                        if (isExpanded) {
                            items(
                                items = langSources,
                                key = { "src_filter_item_${it.mediaType}_${it.id}" },
                            ) { src ->
                                val key = "${src.mediaType.name}_${src.id}"
                                val isEnabled = key !in settings.disabledSourceKeys
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            appState.settingsStore.update { cur ->
                                                val next = if (isEnabled) {
                                                    cur.disabledSourceKeys + key
                                                } else {
                                                    cur.disabledSourceKeys - key
                                                }
                                                cur.copy(disabledSourceKeys = next)
                                            }
                                        }
                                        .padding(start = 48.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = src.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isEnabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Switch(
                                        checked = isEnabled,
                                        onCheckedChange = { checked ->
                                            appState.settingsStore.update { cur ->
                                                val next = if (checked) {
                                                    cur.disabledSourceKeys - key
                                                } else {
                                                    cur.disabledSourceKeys + key
                                                }
                                                cur.copy(disabledSourceKeys = next)
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        item(key = "src_filter_div_$lang") {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }
}

@Composable
private fun ExtensionLanguageFilterScreen(
    appState: DesktopAppState,
    languages: List<String>,
    onBack: () -> Unit,
) {
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current
    val enabled = settings.enabledExtensionLanguages
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val sortedLanguages = remember(languages, query, strings.languageTag) {
        val q = query.trim().lowercase(strings.locale)
        languages
            .map { it to formatLanguageGroupLabel(it, strings) }
            .filter { (code, label) ->
                q.isEmpty() || label.lowercase(strings.locale).contains(q) || code.lowercase().contains(q)
            }
            .sortedWith(
                compareBy(
                    { if (it.first == "all") 0 else 1 },
                    { it.second.lowercase(strings.locale) },
                ),
            )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopAppBar(
            title = stringRes("label_extensions", "Extensions"),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringRes("action_webview_back", "Back"),
                    )
                }
            },
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = stringRes("action_search_hint", "Search…"),
            actions = {
                if (enabled.isNotEmpty()) {
                    TextButton(
                        onClick = { appState.settingsStore.update { it.copy(enabledExtensionLanguages = emptySet()) } },
                    ) { Text(stringRes("all", "All")) }
                }
            },
        )
        HorizontalDivider()
        if (sortedLanguages.isEmpty()) {
            EmptyState(
                title = stringRes("no_results_found", "No results found"),
                subtitle = stringRes("extensionStoresScreen.emptyLabel", "Add an extension store first."),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(sortedLanguages, key = { it.first }) { (lang, label) ->
                        val isOn = enabled.isEmpty() || lang in enabled
                        SwitchPreferenceWidget(
                            title = label,
                            checked = isOn,
                            onCheckedChanged = { checked ->
                                appState.settingsStore.update { cur ->
                                    val base = if (cur.enabledExtensionLanguages.isEmpty()) {
                                        languages.toSet()
                                    } else {
                                        cur.enabledExtensionLanguages
                                    }
                                    val next = if (checked) base + lang else base - lang
                                    cur.copy(
                                        enabledExtensionLanguages = if (next.size == languages.size) {
                                            emptySet()
                                        } else {
                                            next
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceCatalogScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
    initialQuery: String = "",
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val prefsContext = remember { Injekt.get<Context>() }
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val displayMode = settings.libraryDisplayMode

    var mode by remember(source.id, initialQuery) { mutableIntStateOf(if (initialQuery.isNotBlank()) 2 else 0) }
    var query by remember(source.id, initialQuery) { mutableStateOf(initialQuery) }
    var page by remember { mutableIntStateOf(1) }
    var hasNextPage by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loadToken by remember { mutableIntStateOf(0) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    var showDisplayMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSavedSearchesDialog by remember { mutableStateOf(false) }
    var showSaveSearchDialog by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    val favoriteKeys = remember(dbVersion) {
        appState.db.getLibraryEntries().mapTo(hashSetOf()) { Triple(it.mediaType, it.sourceId, it.url) }
    }
    val savedSearches = remember(dbVersion, source.id, source.mediaType) {
        appState.db.getFeedItems().filter { it.sourceId == source.id && it.mediaType == source.mediaType }
    }

    val sourceBaseUrl = remember(source.id, source.mediaType) {
        if (source.isLocal) {
            null
        } else {
            val animeUrl = (appState.extensionManager.getAnimeSource(source.id) as? AnimeHttpSource)?.baseUrl
            val mangaUrl = (appState.extensionManager.getMangaSource(source.id) as? HttpSource)?.baseUrl
            (animeUrl ?: mangaUrl)?.takeIf { it.isNotBlank() }
        }
    }

    val initialFilters = remember(source.id, source.mediaType) {
        appState.extensionManager.getFilterLists(source)
    }
    var activeAnimeFilters by remember(source.id) { mutableStateOf<AnimeFilterList?>(initialFilters.first) }
    var activeMangaFilters by remember(source.id) { mutableStateOf<FilterList?>(initialFilters.second) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var showPrefsDialog by remember { mutableStateOf(false) }

    val hasFilters = (activeAnimeFilters?.isNotEmpty() == true) || (activeMangaFilters?.isNotEmpty() == true)
    LaunchedEffect(source.id, hasFilters, settings.expandSearchFilters) {
        if (settings.expandSearchFilters && hasFilters) {
            showFiltersDialog = true
        }
    }
    val hideInLibForSource = settings.hideInLibraryItems ||
        if (source.mediaType == MediaType.ANIME) {
            settings.hideInAnimeLibraryItems
        } else {
            settings.hideInMangaLibraryItems
        }
    val displayedItems = remember(items, favoriteKeys, hideInLibForSource) {
        if (!hideInLibForSource) {
            items
        } else {
            items.filter { Triple(it.mediaType, it.sourceId, it.url) !in favoriteKeys }
        }
    }

    fun load(reset: Boolean) {
        if (!reset && (loading || !hasNextPage)) return
        if (reset) {
            loadJob?.cancel()
            loadToken += 1
            errorMessage = null
        }
        val token = loadToken
        loadJob = scope.launch {
            loading = true
            val targetPage = if (reset) 1 else page + 1
            runCatching {
                val res = when (mode) {
                    1 -> appState.extensionManager.fetchLatest(source, targetPage)

                    2 -> appState.extensionManager.searchWithFilters(
                        source = source,
                        query = query.trim(),
                        page = targetPage,
                        animeFilters = activeAnimeFilters,
                        mangaFilters = activeMangaFilters,
                    )

                    else -> appState.extensionManager.fetchPopular(source, targetPage)
                }
                if (token != loadToken) return@runCatching
                items = if (reset) res.entries else (items + res.entries).distinctBy { "${it.sourceId}_${it.url}" }
                page = targetPage
                hasNextPage = res.hasNextPage
                errorMessage = null
            }.onFailure { err ->
                if (token != loadToken) return@onFailure
                val msg = err.message ?: strings.getOrDefault("unknown_error", "Unknown error")
                errorMessage = msg
                if (items.isNotEmpty()) {
                    appState.showMessage("${source.name}: $msg")
                }
            }
            if (token == loadToken) {
                loading = false
            }
        }
    }

    fun applySavedSearch(saved: FeedSavedSearchItem) {
        query = saved.query
        if (saved.query.isNotBlank()) {
            if (mode == 2) load(reset = true) else mode = 2
        } else {
            if (mode == 0) load(reset = true) else mode = 0
        }
    }

    fun toggleFavorite(entry: MediaEntry, isFav: Boolean) {
        val persistedId = appState.db.upsertEntry(entry)
        val nextFav = !isFav
        appState.db.setFavorite(persistedId, nextFav)
        appState.showMessage(
            if (nextFav) {
                "${entry.title} — ${strings.getOrDefault("in_library", "In library")}"
            } else {
                "${entry.title} — ${strings.getOrDefault("action_delete", "Removed")}"
            },
        )
    }

    LaunchedEffect(source.id, mode, initialQuery) {
        if (mode != 2 || query.isNotBlank() || hasFilters) load(reset = true)
    }

    LaunchedEffect(gridState, items.size, hasNextPage, loading, displayMode) {
        if (displayMode == LibraryDisplayMode.LIST) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= items.size - 4
        }
            .distinctUntilChanged()
            .filter { it && items.isNotEmpty() && hasNextPage && !loading }
            .collect { load(reset = false) }
    }

    LaunchedEffect(listState, items.size, hasNextPage, loading, displayMode) {
        if (displayMode != LibraryDisplayMode.LIST) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= items.size - 4
        }
            .distinctUntilChanged()
            .filter { it && items.isNotEmpty() && hasNextPage && !loading }
            .collect { load(reset = false) }
    }

    Scaffold(
        topBar = {
            SearchTopAppBar(
                title = source.name,
                navigationIcon = {
                    IconButton(onClick = { appState.pop() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringRes("action_webview_back", "Back"),
                        )
                    }
                },
                searchQuery = query,
                onSearchQueryChange = { query = it },
                searchPlaceholder = "${stringRes("action_search", "Search")} ${source.name}…",
                initialSearchExpanded = initialQuery.isNotBlank(),
                onSearchSubmit = { submitted ->
                    query = submitted
                    if (submitted.isNotBlank() || hasFilters) {
                        if (mode == 2) load(reset = true) else mode = 2
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showDisplayMenu = true }) {
                            Icon(
                                imageVector = if (displayMode == LibraryDisplayMode.LIST) {
                                    Icons.AutoMirrored.Filled.ViewList
                                } else {
                                    Icons.Default.ViewModule
                                },
                                contentDescription = stringRes("action_display_mode", "Display mode"),
                            )
                        }
                        DropdownMenu(
                            expanded = showDisplayMenu,
                            onDismissRequest = { showDisplayMenu = false },
                        ) {
                            listOf(
                                LibraryDisplayMode.COMFORTABLE_GRID,
                                LibraryDisplayMode.COMPACT_GRID,
                                LibraryDisplayMode.LIST,
                            ).forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.localizedLabel()) },
                                    leadingIcon = {
                                        RadioButton(
                                            selected = displayMode == option,
                                            onClick = null,
                                        )
                                    },
                                    onClick = {
                                        showDisplayMenu = false
                                        appState.settingsStore.update { it.copy(libraryDisplayMode = option) }
                                    },
                                )
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringRes("label_more", "More"))
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringRes("source_feed", "Source feed")) },
                                leadingIcon = {
                                    Icon(Icons.Default.DynamicFeed, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    appState.push(DesktopRoute.SourceFeed(source))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringRes("desktop_save_search", "Save search")) },
                                leadingIcon = {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showSaveSearchDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${stringRes("desktop_saved_searches", "Saved searches")} " +
                                            "(${savedSearches.size})",
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Bookmark, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showSavedSearchesDialog = true
                                },
                            )
                            if (sourceBaseUrl != null) {
                                DropdownMenuItem(
                                    text = { Text(stringRes("action_open_in_browser", "Open in browser")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Public, contentDescription = null)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        openUrlInBrowser(sourceBaseUrl)
                                    },
                                )
                            }
                            if (!source.isLocal) {
                                DropdownMenuItem(
                                    text = { Text(stringRes("source_settings", "Source settings")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Settings, contentDescription = null)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showPrefsDialog = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (hasFilters) {
                ExtendedFloatingActionButton(
                    onClick = { showFiltersDialog = true },
                    icon = { Icon(Icons.Default.FilterList, contentDescription = null) },
                    text = { Text(stringRes("action_filter", "Filter")) },
                )
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = mode == 0,
                    onClick = {
                        if (mode == 0) load(reset = true) else mode = 0
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                    label = { Text(stringRes("popular", "Popular")) },
                )
                if (source.supportsLatest) {
                    FilterChip(
                        selected = mode == 1,
                        onClick = {
                            if (mode == 1) load(reset = true) else mode = 1
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.NewReleases,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        label = { Text(stringRes("latest", "Latest")) },
                    )
                }
                if (hasFilters) {
                    FilterChip(
                        selected = mode == 2,
                        onClick = { showFiltersDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = if (mode == 2) {
                                    MaterialTheme.colorScheme.active
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        label = { Text(stringRes("action_filter", "Filter")) },
                    )
                }

                VerticalDivider(modifier = Modifier.height(24.dp))

                FilterChip(
                    selected = false,
                    onClick = { showSavedSearchesDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                    label = {
                        Text(
                            if (savedSearches.isEmpty()) {
                                stringRes("desktop_saved_searches", "Saved searches")
                            } else {
                                "${stringRes("desktop_saved_searches", "Saved searches")} (${savedSearches.size})"
                            },
                        )
                    },
                )

                FilterChip(
                    selected = false,
                    onClick = { showSaveSearchDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                    label = { Text(stringRes("desktop_save_search", "Save search")) },
                )

                savedSearches.take(6).forEach { saved ->
                    val isCurrent = mode == 2 && query.trim().equals(saved.query.trim(), ignoreCase = true) &&
                        saved.query.isNotBlank()
                    InputChip(
                        selected = isCurrent,
                        onClick = { applySavedSearch(saved) },
                        label = { Text(saved.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringRes("action_delete", "Delete"),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { appState.db.deleteFeedItem(saved.id) },
                            )
                        },
                    )
                }
            }
            HorizontalDivider()

            when {
                loading && items.isEmpty() -> LoadingState()

                items.isEmpty() && errorMessage != null -> Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { load(reset = true) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringRes("action_retry", "Retry"))
                        }
                        if (sourceBaseUrl != null) {
                            OutlinedButton(onClick = { openUrlInBrowser(sourceBaseUrl) }) {
                                Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringRes("action_open_in_browser", "Open in browser"))
                            }
                        }
                    }
                }

                items.isEmpty() -> EmptyState(
                    title = stringRes("no_results_found", "No results found"),
                    subtitle = source.name,
                )

                displayMode == LibraryDisplayMode.LIST -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(displayedItems, key = { "${it.sourceId}_${it.url}" }) { entry ->
                            val isFav = Triple(entry.mediaType, entry.sourceId, entry.url) in favoriteKeys
                            SourceCatalogListItem(
                                entry = entry,
                                isFavorite = isFav,
                                onClick = { appState.openOrCreateEntry(entry) },
                                onLongClick = { toggleFavorite(entry, isFav) },
                            )
                        }
                        if (loading && displayedItems.isNotEmpty()) {
                            item(key = "catalog_loading_more_list") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }

                else -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(128.dp),
                        state = gridState,
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(displayedItems, key = { "${it.sourceId}_${it.url}" }) { entry ->
                            val isFav = Triple(entry.mediaType, entry.sourceId, entry.url) in favoriteKeys
                            SourceCatalogGridItem(
                                entry = entry,
                                isFavorite = isFav,
                                compact = displayMode == LibraryDisplayMode.COMPACT_GRID,
                                onClick = { appState.openOrCreateEntry(entry) },
                                onLongClick = { toggleFavorite(entry, isFav) },
                            )
                        }
                        if (loading && displayedItems.isNotEmpty()) {
                            item(key = "catalog_loading_more_grid", span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(gridState)
                }
            }
        }
    }

    if (showSaveSearchDialog) {
        val defaultName = remember(source.name, query) {
            if (query.isNotBlank()) "${source.name}: ${query.trim()}" else source.name
        }
        var searchName by remember(defaultName) { mutableStateOf(defaultName) }
        var searchQueryDraft by remember(query) { mutableStateOf(query) }
        AlertDialog(
            onDismissRequest = { showSaveSearchDialog = false },
            title = { Text(stringRes("desktop_save_search", "Save search"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchName,
                        onValueChange = { searchName = it },
                        label = { Text(stringRes("name", "Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = searchQueryDraft,
                        onValueChange = { searchQueryDraft = it },
                        label = { Text(stringRes("action_search", "Search")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveSearchDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    enabled = searchName.isNotBlank(),
                    onClick = {
                        appState.db.upsertFeedItem(
                            FeedSavedSearchItem(
                                mediaType = source.mediaType,
                                sourceId = source.id,
                                name = searchName.trim(),
                                query = searchQueryDraft.trim(),
                            ),
                        )
                        showSaveSearchDialog = false
                        appState.showMessage("${strings.getOrDefault("action_save", "Saved")}: ${searchName.trim()}")
                    },
                ) { Text(stringRes("action_save", "Save")) }
            },
        )
    }

    if (showSavedSearchesDialog) {
        val dialogListState = rememberLazyListState()
        AlertDialog(
            onDismissRequest = { showSavedSearchesDialog = false },
            title = { Text(stringRes("desktop_saved_searches", "Saved searches"), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.width(440.dp).heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (savedSearches.isEmpty()) {
                        Text(
                            text = stringRes("empty_screen", "No saved searches for this source yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                            LazyColumn(
                                state = dialogListState,
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(savedSearches, key = { it.id }) { saved ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showSavedSearchesDialog = false
                                                applySavedSearch(saved)
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(
                                                horizontal = 12.dp,
                                                vertical = 8.dp,
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = saved.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (saved.query.isNotBlank()) {
                                                    Text(
                                                        text = "\"${saved.query}\"",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { appState.db.deleteFeedItem(saved.id) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = stringRes("action_delete", "Delete"),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            DesktopVerticalScrollbar(dialogListState)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSavedSearchesDialog = false
                        showSaveSearchDialog = true
                    },
                ) { Text(stringRes("desktop_save_search", "Save search")) }
            },
            confirmButton = {
                TextButton(onClick = { showSavedSearchesDialog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    if (showFiltersDialog) {
        SourceFilterDialog(
            sourceName = source.name,
            animeFilters = activeAnimeFilters,
            mangaFilters = activeMangaFilters,
            onApplyAnime = { updated ->
                activeAnimeFilters = updated
                showFiltersDialog = false
                if (mode == 2) load(reset = true) else mode = 2
            },
            onApplyManga = { updated ->
                activeMangaFilters = updated
                showFiltersDialog = false
                if (mode == 2) load(reset = true) else mode = 2
            },
            onSaveToFeed = { savedName ->
                appState.db.upsertFeedItem(
                    FeedSavedSearchItem(
                        mediaType = source.mediaType,
                        sourceId = source.id,
                        name = savedName.ifBlank { source.name },
                        query = query.trim(),
                    ),
                )
                appState.showMessage("${strings.getOrDefault("action_save", "Saved")}: $savedName")
            },
            onDismiss = { showFiltersDialog = false },
        )
    }

    if (showPrefsDialog) {
        SourcePreferencesDialog(
            sourceName = source.name,
            animeSource = appState.extensionManager.getAnimeSource(source.id),
            mangaSource = appState.extensionManager.getMangaSource(source.id),
            prefsContext = prefsContext,
            appState = appState,
            onDismiss = { showPrefsDialog = false },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SourceCatalogGridItem(
    entry: MediaEntry,
    isFavorite: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ItemCoverBook(
                url = entry.thumbnailUrl,
                contentDescription = entry.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isFavorite) DISABLED_ALPHA else 1f),
            )
            if (isFavorite) {
                BadgeGroup(modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                    BadgeIconBox(
                        icon = Icons.Default.CollectionsBookmark,
                        color = MaterialTheme.colorScheme.secondary,
                        iconColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
            if (compact) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xAA000000)),
                            ),
                        ),
                )
                Text(
                    text = entry.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        shadow = Shadow(
                            color = Color.Black,
                            offset = Offset.Zero,
                            blurRadius = 4f,
                        ),
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(8.dp),
                )
            }
        }
        if (!compact) {
            Text(
                text = entry.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(4.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SourceCatalogListItem(
    entry: MediaEntry,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCoverBook(
            url = entry.thumbnailUrl,
            contentDescription = entry.title,
            modifier = Modifier
                .width(40.dp)
                .alpha(if (isFavorite) DISABLED_ALPHA else 1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isFavorite) {
            Spacer(Modifier.width(8.dp))
            BadgeGroup {
                BadgeIconBox(
                    icon = Icons.Default.CollectionsBookmark,
                    color = MaterialTheme.colorScheme.secondary,
                    iconColor = MaterialTheme.colorScheme.onSecondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceFeedScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val listState = rememberLazyListState()
    val savedSearches = remember(dbVersion, source.id, source.mediaType) {
        appState.db.getFeedItems().filter { it.sourceId == source.id && it.mediaType == source.mediaType }
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var popularEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var latestEntries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    val savedResults = remember { mutableStateMapOf<Long, List<MediaEntry>>() }

    LaunchedEffect(source.id, source.mediaType, savedSearches, refreshTick) {
        loading = true
        popularEntries = runCatching {
            appState.extensionManager.fetchPopular(source, 1).entries
        }.getOrDefault(emptyList())
        if (source.supportsLatest) {
            latestEntries = runCatching {
                appState.extensionManager.fetchLatest(source, 1).entries
            }.getOrDefault(emptyList())
        }
        savedSearches.forEach { saved ->
            val entries = runCatching {
                if (saved.query.isNotBlank()) {
                    appState.extensionManager.search(source, saved.query, 1).entries
                } else {
                    appState.extensionManager.fetchPopular(source, 1).entries
                }
            }.getOrDefault(emptyList())
            savedResults[saved.id] = entries
        }
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(source.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = stringRes("source_feed", "Source feed"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { appState.pop() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringRes("action_bar_up_description", "Back"),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { refreshTick++ }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (loading && popularEntries.isEmpty() && latestEntries.isEmpty()) {
                    item {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    }
                }
                item(key = "popular") {
                    SourceFeedCarouselSection(
                        title = stringRes("popular", "Popular"),
                        entries = popularEntries,
                        loading = loading,
                        onSeeAll = { appState.push(DesktopRoute.SourceCatalog(source)) },
                        onEntryClick = { appState.openOrCreateEntry(it) },
                    )
                }
                if (source.supportsLatest) {
                    item(key = "latest") {
                        SourceFeedCarouselSection(
                            title = stringRes("latest", "Latest"),
                            entries = latestEntries,
                            loading = loading,
                            onSeeAll = { appState.push(DesktopRoute.SourceCatalog(source)) },
                            onEntryClick = { appState.openOrCreateEntry(it) },
                        )
                    }
                }
                items(savedSearches, key = { "saved_${it.id}" }) { saved ->
                    SourceFeedCarouselSection(
                        title = saved.name,
                        subtitle = saved.query.takeIf { it.isNotBlank() }?.let { "\"$it\"" },
                        entries = savedResults[saved.id].orEmpty(),
                        loading = loading,
                        onSeeAll = {
                            appState.push(DesktopRoute.SourceCatalog(source, initialQuery = saved.query))
                        },
                        onEntryClick = { appState.openOrCreateEntry(it) },
                    )
                }
            }
            DesktopVerticalScrollbar(listState)
        }
    }
}

@Composable
private fun SourceFeedCarouselSection(
    title: String,
    entries: List<MediaEntry>,
    loading: Boolean,
    onSeeAll: () -> Unit,
    onEntryClick: (MediaEntry) -> Unit,
    subtitle: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onSeeAll) {
                Text(stringRes("label_more", "See all"))
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (entries.isEmpty()) {
            Text(
                text = if (loading) {
                    stringRes("loading", "Loading…")
                } else {
                    stringRes("no_results_found", "No results found")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(entries.take(20), key = { it.url }) { entry ->
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEntryClick(entry) },
                    ) {
                        ItemCoverBook(
                            url = entry.effectiveCoverUrl,
                            contentDescription = entry.effectiveTitle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.effectiveTitle,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
