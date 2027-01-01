package eu.kanade.presentation.browse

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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Download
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
import eu.kanade.presentation.browse.manga.GlobalMangaSearchScreen
import eu.kanade.presentation.browse.manga.MangaExtensionDetailsScreen
import eu.kanade.presentation.browse.manga.MangaExtensionFilterScreen
import eu.kanade.presentation.browse.manga.MangaExtensionsScreen
import eu.kanade.presentation.browse.manga.MangaSourcesFilterScreen
import eu.kanade.presentation.browse.manga.MangaSourcesScreen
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Refresh
import org.json.JSONObject
import tachiyomi.presentation.core.theme.active
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs

val SOURCE_BADGE_COLORS = listOf(
    androidx.compose.ui.graphics.Color(0xFF1565C0),
    androidx.compose.ui.graphics.Color(0xFF2E7D32),
    androidx.compose.ui.graphics.Color(0xFF6A1B9A),
    androidx.compose.ui.graphics.Color(0xFFC62828),
    androidx.compose.ui.graphics.Color(0xFF00695C),
    androidx.compose.ui.graphics.Color(0xFFEF6C00),
    androidx.compose.ui.graphics.Color(0xFF283593),
    androidx.compose.ui.graphics.Color(0xFF4E342E),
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
    var extRefreshing by remember { mutableStateOf(false) }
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
        if (detailsTarget != null && detailsTarget.first.mangaSources.isNotEmpty() &&
            detailsTarget.first.animeSources.isEmpty()
        ) {
            eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaExtensionDetailsScreen(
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
        } else if (detailsTarget != null) {
            eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeExtensionDetailsScreen(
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
        } else if (showSourcesFilter && activeSourcesType == MediaType.MANGA) {
            eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesFilterScreen(
                appState = appState,
                onBack = { showSourcesFilter = false },
            )
        } else if (showSourcesFilter) {
            eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesFilterScreen(
                appState = appState,
                onBack = { showSourcesFilter = false },
            )
        } else if (showExtFilterDialog && activeExtType == MediaType.MANGA) {
            eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionFilterScreen(
                appState = appState,
                languages = availableExtLanguages,
                onBack = { showExtFilterDialog = false },
            )
        } else if (showExtFilterDialog) {
            eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionFilterScreen(
                appState = appState,
                languages = availableExtLanguages,
                onBack = { showExtFilterDialog = false },
            )
        } else if (showGlobalSearch && selectedTab == 1) {
            eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchScreen(
                appState = appState,
                query = globalQuery,
                onQueryChange = { globalQuery = it },
                searchTrigger = searchTrigger,
                onBack = { showGlobalSearch = false },
            )
        } else if (showGlobalSearch) {
            eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchScreen(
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
                                    imageVector = MaterialSymbols.Rounded.FilterList,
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
                                imageVector = MaterialSymbols.Rounded.FilterList,
                                contentDescription = stringRes("action_filter", "Filter"),
                                tint = if (settings.enabledExtensionLanguages.isNotEmpty()) {
                                    MaterialTheme.colorScheme.active
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        IconButton(onClick = { if (!extRefreshing) extRefreshTrigger++ }, enabled = !extRefreshing) {
                            if (extRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    MaterialSymbols.Rounded.Refresh,
                                    contentDescription = stringRes("action_retry", "Refresh"),
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { showExtMenu = true }) {
                                Icon(
                                    MaterialSymbols.Rounded.MoreVert,
                                    contentDescription = stringRes("label_more", "More"),
                                )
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
                                                "${stringRes(
                                                    "ext_content_warning_nsfw",
                                                    "18+",
                                                )}: ${stringRes("off", "Off")}"
                                            } else {
                                                "${stringRes(
                                                    "ext_content_warning_nsfw",
                                                    "18+",
                                                )}: ${stringRes("pref_show_nsfw_source", "Show NSFW sources (18+)")}"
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
                0 -> eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesTab(appState)

                1 -> eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesTab(appState)

                2 -> eu.kanade.tachiyomi.ui.browse.feed.FeedTab(appState)

                3 -> eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsTab(
                    appState = appState,
                    searchQuery = extensionQuery,
                    refreshTrigger = extRefreshTrigger,
                    onOpenRepos = { showExtReposDialog = true },
                    onOpenDetails = { ext, store -> activeExtDetails = ext to store },
                    onLanguagesAvailable = { availableExtLanguages = it },
                    onLoadingChange = { extRefreshing = it },
                )

                4 -> eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsTab(
                    appState = appState,
                    searchQuery = extensionQuery,
                    refreshTrigger = extRefreshTrigger,
                    onOpenRepos = { showExtReposDialog = true },
                    onOpenDetails = { ext, store -> activeExtDetails = ext to store },
                    onLanguagesAvailable = { availableExtLanguages = it },
                    onLoadingChange = { extRefreshing = it },
                )
            }
        }
    }
}
