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
import com.animetail.desktop.ui.screens.SOURCE_BADGE_COLORS


@Composable
fun SourcesFilterScreen(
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

