package eu.kanade.presentation.browse.anime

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import com.animetail.desktop.data.setFavoriteByEntry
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
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeSourcePreferencesScreen
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.SourceFilterAnimeDialog
import eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaSourcePreferencesScreen
import eu.kanade.tachiyomi.ui.browse.manga.source.browse.SourceFilterMangaDialog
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.json.JSONObject
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import eu.kanade.presentation.browse.*
import eu.kanade.presentation.browse.anime.*
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceCompactGridItem
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceListItem
import eu.kanade.presentation.browse.manga.components.BrowseMangaSourceCompactGridItem
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceComfortableGridItem
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceToolbar
import eu.kanade.presentation.browse.anime.components.BrowseSourceFloatingActionButton
import eu.kanade.presentation.browse.manga.components.BrowseMangaSourceComfortableGridItem
import eu.kanade.presentation.browse.manga.components.BrowseMangaSourceListItem
import eu.kanade.presentation.browse.manga.components.BrowseMangaSourceToolbar
import eu.kanade.presentation.browse.BrowseSourceLoadingItem
import eu.kanade.presentation.browse.SOURCE_BADGE_COLORS
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ViewList
import mihon.icons.materialsymbols.rounded.Bookmark
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.Error
import mihon.icons.materialsymbols.rounded.Favorite
import mihon.icons.materialsymbols.rounded.ViewModule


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
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val extrasVersion by appState.extrasStore.changes.collectAsState()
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
        appState.sqlDelight.getLibraryEntries(extrasStore = appState.extrasStore)
            .mapTo(hashSetOf()) { Triple(it.mediaType, it.sourceId, it.url) }
    }
    val savedSearches = remember(extrasVersion, source.id, source.mediaType) {
        appState.extrasStore.getFeedItems().filter { it.sourceId == source.id && it.mediaType == source.mediaType }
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
                if (err is kotlinx.coroutines.CancellationException) throw err
                if (token != loadToken) return@onFailure
                runCatching {
                    com.animetail.desktop.core.CrashLogger.log(
                        appState.paths,
                        "BrowseSource:${source.name}",
                        err,
                    )
                }
                val msg = err.message?.takeIf { it.isNotBlank() }
                    ?: err.javaClass.simpleName.ifBlank { strings.getOrDefault("unknown_error", "Unknown error") }
                logcat.LogcatBridge.emit(
                    logcat.LogPriority.ERROR,
                    "BrowseSource",
                    "${source.name}: $msg",
                )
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

    val savedFiltersFile = remember(appState.paths.rootDir) {
        File(appState.paths.rootDir, "saved_search_filters.json")
    }
    val filterSerializer = remember { FilterSerializer() }

    fun applySavedSearch(saved: FeedSavedSearchItem) {
        query = saved.query
        val restored = activeAnimeFilters
        if (restored != null) {
            runCatching {
                if (savedFiltersFile.exists()) {
                    val obj = JSONObject(savedFiltersFile.readText(Charsets.UTF_8))
                    val key = "${source.mediaType.name}_${source.id}_${saved.name}"
                    val raw = obj.optString(key, "").takeIf { it.isNotBlank() }
                    if (raw != null) {
                        filterSerializer.deserialize(restored, Json.parseToJsonElement(raw).jsonArray)
                        activeAnimeFilters = AnimeFilterList(restored.list.toList())
                    }
                }
            }
        }
        if (saved.query.isNotBlank() || hasFilters) {
            if (mode == 2) load(reset = true) else mode = 2
        } else {
            if (mode == 0) load(reset = true) else mode = 0
        }
    }

    fun toggleFavorite(entry: MediaEntry, isFav: Boolean) {
        appState.sqlDelight.upsertEntry(entry)
        val nextFav = !isFav
        appState.sqlDelight.setFavoriteByEntry(entry, nextFav)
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

    LaunchedEffect(gridState, items.size, hasNextPage, loading, errorMessage, displayMode) {
        if (displayMode == LibraryDisplayMode.LIST || errorMessage != null) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= items.size - 4
        }
            .distinctUntilChanged()
            .filter { it && items.isNotEmpty() && hasNextPage && !loading && errorMessage == null }
            .collect { load(reset = false) }
    }

    LaunchedEffect(listState, items.size, hasNextPage, loading, errorMessage, displayMode) {
        if (displayMode != LibraryDisplayMode.LIST || errorMessage != null) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= items.size - 4
        }
            .distinctUntilChanged()
            .filter { it && items.isNotEmpty() && hasNextPage && !loading && errorMessage == null }
            .collect { load(reset = false) }
    }

    Scaffold(
        topBar = {
            val toolbarActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                    Box {
                        IconButton(onClick = { showDisplayMenu = true }) {
                            Icon(
                                imageVector = if (displayMode == LibraryDisplayMode.LIST) {
                                    MaterialSymbols.AutoMirroredRounded.ViewList
                                } else {
                                    MaterialSymbols.Rounded.ViewModule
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
                                    Icon(MaterialSymbols.Rounded.BookmarkAdd, contentDescription = null)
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
                                    Icon(MaterialSymbols.Rounded.Bookmark, contentDescription = null)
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
                }
            if (source.mediaType == MediaType.MANGA) {
                BrowseMangaSourceToolbar(
                    title = source.name,
                    searchQuery = query,
                    searchPlaceholder = "${stringRes("action_search", "Search")} ${source.name}…",
                    initialSearchExpanded = initialQuery.isNotBlank(),
                    onSearchQueryChange = { query = it },
                    onSearchSubmit = { submitted ->
                        query = submitted
                        if (submitted.isNotBlank() || hasFilters) {
                            if (mode == 2) load(reset = true) else mode = 2
                        }
                    },
                    onBack = { appState.pop() },
                    actions = toolbarActions,
                )
            } else {
                BrowseAnimeSourceToolbar(
                    title = source.name,
                    searchQuery = query,
                    searchPlaceholder = "${stringRes("action_search", "Search")} ${source.name}…",
                    initialSearchExpanded = initialQuery.isNotBlank(),
                    onSearchQueryChange = { query = it },
                    onSearchSubmit = { submitted ->
                        query = submitted
                        if (submitted.isNotBlank() || hasFilters) {
                            if (mode == 2) load(reset = true) else mode = 2
                        }
                    },
                    onBack = { appState.pop() },
                    actions = toolbarActions,
                )
            }
        },
        floatingActionButton = {
            if (hasFilters) {
                BrowseSourceFloatingActionButton(onOpenFilters = { showFiltersDialog = true })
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
                            imageVector = MaterialSymbols.Rounded.Favorite,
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
                            imageVector = MaterialSymbols.Rounded.Bookmark,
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
                            imageVector = MaterialSymbols.Rounded.BookmarkAdd,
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
                                    .clickable { appState.extrasStore.deleteFeedItem(saved.id) },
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
                        imageVector = MaterialSymbols.Rounded.Error,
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
                        items(
                            displayedItems.distinctBy { "${it.sourceId}_${it.url}" },
                            key = { "${it.sourceId}_${it.url}" },
                        ) { entry ->
                            val isFav = Triple(entry.mediaType, entry.sourceId, entry.url) in favoriteKeys
                            if (source.mediaType == MediaType.MANGA) {
                                BrowseMangaSourceListItem(
                                    entry = entry,
                                    isFavorite = isFav,
                                    onClick = { appState.openOrCreateEntry(entry) },
                                    onLongClick = { toggleFavorite(entry, isFav) },
                                )
                            } else {
                                BrowseAnimeSourceListItem(
                                    entry = entry,
                                    isFavorite = isFav,
                                    onClick = { appState.openOrCreateEntry(entry) },
                                    onLongClick = { toggleFavorite(entry, isFav) },
                                )
                            }
                        }
                        if (loading && displayedItems.isNotEmpty()) {
                            item(key = "catalog_loading_more_list") {
                                BrowseSourceLoadingItem()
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
                        items(
                            displayedItems.distinctBy { "${it.sourceId}_${it.url}" },
                            key = { "${it.sourceId}_${it.url}" },
                        ) { entry ->
                            val isFav = Triple(entry.mediaType, entry.sourceId, entry.url) in favoriteKeys
                            if (source.mediaType == MediaType.MANGA) {
                                if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                                    BrowseMangaSourceCompactGridItem(
                                        entry = entry,
                                        isFavorite = isFav,
                                        compact = true,
                                        onClick = { appState.openOrCreateEntry(entry) },
                                        onLongClick = { toggleFavorite(entry, isFav) },
                                    )
                                } else {
                                    BrowseMangaSourceComfortableGridItem(
                                        entry = entry,
                                        isFavorite = isFav,
                                        onClick = { appState.openOrCreateEntry(entry) },
                                        onLongClick = { toggleFavorite(entry, isFav) },
                                    )
                                }
                            } else {
                                if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                                    BrowseAnimeSourceCompactGridItem(
                                        entry = entry,
                                        isFavorite = isFav,
                                        compact = true,
                                        onClick = { appState.openOrCreateEntry(entry) },
                                        onLongClick = { toggleFavorite(entry, isFav) },
                                    )
                                } else {
                                    BrowseAnimeSourceComfortableGridItem(
                                        entry = entry,
                                        isFavorite = isFav,
                                        onClick = { appState.openOrCreateEntry(entry) },
                                        onLongClick = { toggleFavorite(entry, isFav) },
                                    )
                                }
                            }
                        }
                        if (loading && displayedItems.isNotEmpty()) {
                            item(key = "catalog_loading_more_grid", span = { GridItemSpan(maxLineSpan) }) {
                                BrowseSourceLoadingItem()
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
        eu.kanade.presentation.browse.SaveSearchDialog(
            defaultName = defaultName,
            initialQuery = query,
            onSave = { trimmedName, trimmedQuery ->
                appState.extrasStore.upsertFeedItem(
                    FeedSavedSearchItem(
                        mediaType = source.mediaType,
                        sourceId = source.id,
                        name = trimmedName,
                        query = trimmedQuery,
                    ),
                )
                activeAnimeFilters?.takeIf { it.isNotEmpty() }?.let { af ->
                    runCatching {
                        val serialized = filterSerializer.serialize(af).toString()
                        val obj = if (savedFiltersFile.exists()) {
                            runCatching { JSONObject(savedFiltersFile.readText(Charsets.UTF_8)) }
                                .getOrDefault(JSONObject())
                        } else {
                            JSONObject()
                        }
                        obj.put("${source.mediaType.name}_${source.id}_$trimmedName", serialized)
                        savedFiltersFile.parentFile?.mkdirs()
                        savedFiltersFile.writeText(obj.toString(), Charsets.UTF_8)
                    }
                }
                showSaveSearchDialog = false
                appState.showMessage("${strings.getOrDefault("action_save", "Saved")}: $trimmedName")
            },
            onDismiss = { showSaveSearchDialog = false },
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
                                            IconButton(onClick = { appState.extrasStore.deleteFeedItem(saved.id) }) {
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
        val saveToFeed: (String) -> Unit = { savedName ->
            appState.extrasStore.upsertFeedItem(
                FeedSavedSearchItem(
                    mediaType = source.mediaType,
                    sourceId = source.id,
                    name = savedName.ifBlank { source.name },
                    query = query.trim(),
                ),
            )
            appState.showMessage("${strings.getOrDefault("action_save", "Saved")}: $savedName")
        }
        val animeFilters = activeAnimeFilters
        val mangaFilters = activeMangaFilters
        if (source.mediaType == MediaType.MANGA && mangaFilters != null) {
            SourceFilterMangaDialog(
                sourceName = source.name,
                filters = mangaFilters,
                onApply = { updated ->
                    activeMangaFilters = updated
                    showFiltersDialog = false
                    if (mode == 2) load(reset = true) else mode = 2
                },
                onSaveToFeed = saveToFeed,
                onDismiss = { showFiltersDialog = false },
            )
        } else if (animeFilters != null) {
            SourceFilterAnimeDialog(
                sourceName = source.name,
                filters = animeFilters,
                onApply = { updated ->
                    activeAnimeFilters = updated
                    showFiltersDialog = false
                    if (mode == 2) load(reset = true) else mode = 2
                },
                onSaveToFeed = saveToFeed,
                onDismiss = { showFiltersDialog = false },
            )
        } else {
            SourceFilterDialog(
                sourceName = source.name,
                animeFilters = animeFilters,
                mangaFilters = mangaFilters,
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
                onSaveToFeed = saveToFeed,
                onDismiss = { showFiltersDialog = false },
            )
        }
    }

    if (showPrefsDialog) {
        val animeSrc = appState.extensionManager.getAnimeSource(source.id)
        val mangaSrc = appState.extensionManager.getMangaSource(source.id)
        if (source.mediaType == MediaType.MANGA && mangaSrc != null) {
            MangaSourcePreferencesScreen(
                sourceName = source.name,
                mangaSource = mangaSrc,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { showPrefsDialog = false },
            )
        } else if (animeSrc != null) {
            AnimeSourcePreferencesScreen(
                sourceName = source.name,
                animeSource = animeSrc,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { showPrefsDialog = false },
            )
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceCatalogGridItem(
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
fun SourceCatalogListItem(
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

