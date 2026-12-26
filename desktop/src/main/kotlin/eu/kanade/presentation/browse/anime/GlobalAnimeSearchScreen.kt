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
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchCardRowItem
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchToolbar
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchCardRowItem
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchToolbar
import com.animetail.desktop.ui.screens.SOURCE_BADGE_COLORS


sealed interface GlobalSourceResult {
    data object Loading : GlobalSourceResult
    data class Success(val items: List<MediaEntry>) : GlobalSourceResult
    data class Error(val message: String) : GlobalSourceResult
}


enum class GlobalSourceScope {
    PINNED_ONLY,
    ALL,
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlobalSearchScreen(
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
        if (visibleSources.any { it.mediaType == MediaType.MANGA } && visibleSources.none { it.mediaType == MediaType.ANIME }) {
            GlobalMangaSearchToolbar(
                query = query,
                progressDone = progressDone,
                progressTotal = progressTotal,
                onQueryChange = onQueryChange,
                onSearchSubmit = { runSearch(it) },
                onBack = onBack,
            )
        } else {
            GlobalAnimeSearchToolbar(
                query = query,
                progressDone = progressDone,
                progressTotal = progressTotal,
                onQueryChange = onQueryChange,
                onSearchSubmit = { runSearch(it) },
                onBack = onBack,
            )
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
                                            if (entry.mediaType == MediaType.MANGA) {
                                                GlobalMangaSearchCardRowItem(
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
                                            } else GlobalAnimeSearchCardRowItem(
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
fun GlobalSearchCard(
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

