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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewModule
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
import eu.kanade.presentation.browse.SOURCE_BADGE_COLORS
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Add
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Visibility
import mihon.icons.materialsymbols.rounded.VisibilityOff


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionStoresScreen(
    appState: DesktopAppState,
    mediaType: MediaType,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val repos = remember(dbVersion, mediaType) {
        appState.sqlDelight.getExtensionRepos(mediaType, appState.extrasStore)
    }
    var refreshing by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<com.animetail.desktop.data.ExtensionRepo?>(null) }
    var repoUrlInput by remember { mutableStateOf("") }

    fun refreshStoresNow() {
        if (refreshing) return
        scope.launch {
            refreshing = true
            try {
                var totalFound = 0
                var failedCount = 0
                repos.filter { it.enabled }.forEach { repo ->
                    runCatching {
                        totalFound += appState.extensionManager.repoService
                            .fetchRepoExtensions(repo, forceRefresh = true)
                            .size
                    }.onFailure { err ->
                        failedCount++
                        appState.showMessage("Repo ${repo.name}: ${err.message}")
                    }
                }
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    appState.extensionManager.reloadAll()
                }
                appState.refreshExtensionUpdatesCount()
                onRefresh()
                if (failedCount == 0) {
                    val label = strings.getOrDefault("extensionStores", "Extension stores")
                    val updates = appState.extensionUpdatesCount.value
                    val updatesLabel = strings.getOrDefault("ext_updates_pending", "Updates pending")
                    appState.showMessage("$label: $totalFound • $updatesLabel: $updates")
                }
            } finally {
                refreshing = false
            }
        }
    }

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
                    IconButton(onClick = { refreshStoresNow() }, enabled = !refreshing) {
                        if (refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                        }
                    }
                },
            )
            if (refreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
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
                                                    MaterialSymbols.Rounded.Public,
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
                                                    MaterialSymbols.Rounded.ContentCopy,
                                                    contentDescription = stringRes("action_copy_link", "Copy link"),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    appState.sqlDelight.setRepoEnabled(
                                                        repo.baseUrl,
                                                        isDisabled,
                                                        appState.extrasStore,
                                                    )
                                                    onRefresh()
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (isDisabled) {
                                                        MaterialSymbols.Rounded.VisibilityOff
                                                    } else {
                                                        MaterialSymbols.Rounded.Visibility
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
                                                    MaterialSymbols.Rounded.Delete,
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
            icon = { Icon(MaterialSymbols.Rounded.Add, contentDescription = null) },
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
                            appState.sqlDelight.upsertExtensionRepo(normalized)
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
                        appState.sqlDelight.deleteExtensionRepoByBaseUrl(repo.baseUrl)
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

