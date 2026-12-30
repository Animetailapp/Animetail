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
import tachiyomi.presentation.core.components.ListGroupHeader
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
import eu.kanade.presentation.browse.anime.components.BaseAnimeSourceItem
import eu.kanade.presentation.browse.manga.components.BaseMangaSourceItem
import eu.kanade.presentation.browse.components.ContentWarningLabel
import eu.kanade.presentation.browse.components.ExtensionPill
import eu.kanade.presentation.browse.SOURCE_BADGE_COLORS
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.PushPin


@Composable
fun SourcesTab(appState: DesktopAppState, mediaType: MediaType) {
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
                    if (src.mediaType == MediaType.MANGA) {
                        BaseMangaSourceItem(
                            source = src,
                            isPinned = true,
                            showLatestButton = settings.sourceNavigation,
                            onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onTogglePin = { togglePin(src) },
                        )
                    } else {
                        BaseAnimeSourceItem(
                            source = src,
                            isPinned = true,
                            showLatestButton = settings.sourceNavigation,
                            onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onTogglePin = { togglePin(src) },
                        )
                    }
                }
            }

            groupedByLang.forEach { (groupLabel, groupSources) ->
                item(key = "lang_$groupLabel") {
                    ListGroupHeader(text = groupLabel)
                }
                items(groupSources, key = { "${it.mediaType}_${it.id}" }) { src ->
                    val isPinned = "${src.mediaType.name}_${src.id}" in pinnedKeys
                    if (src.mediaType == MediaType.MANGA) {
                        BaseMangaSourceItem(
                            source = src,
                            isPinned = isPinned,
                            showLatestButton = settings.sourceNavigation,
                            onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onTogglePin = { togglePin(src) },
                        )
                    } else {
                        BaseAnimeSourceItem(
                            source = src,
                            isPinned = isPinned,
                            showLatestButton = settings.sourceNavigation,
                            onClick = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onOpenLatest = { appState.push(DesktopRoute.SourceCatalog(src)) },
                            onTogglePin = { togglePin(src) },
                        )
                    }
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
fun SourceFlatRow(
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
                imageVector = if (isPinned) MaterialSymbols.Rounded.PushPin else MaterialSymbols.Rounded.PushPin,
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


fun formatRepoDisplayName(name: String, indexUrl: String, mediaType: MediaType): String =
    if (name.equals("repo", ignoreCase = true) || name.isBlank()) {
        ExtensionRepoService.normalizeRepo(indexUrl, mediaType).name
    } else {
        name
    }


fun formatLanguageGroupLabel(lang: String, strings: DesktopStrings): String {
    val clean = lang.trim().lowercase(Locale.ROOT)
    return when (clean) {
        "local" -> strings.getOrDefault("label_local", "Local")
        else -> LocaleManager.getSourceLanguageDisplayName(clean, strings)
    }
}

