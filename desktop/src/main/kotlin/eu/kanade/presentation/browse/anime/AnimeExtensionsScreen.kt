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
import eu.kanade.presentation.browse.SOURCE_BADGE_COLORS
import eu.kanade.presentation.browse.components.ContentWarningLabel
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
import tachiyomi.presentation.core.components.ListGroupHeader
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtensionsTab(
    appState: DesktopAppState,
    mediaType: MediaType,
    searchQuery: String,
    refreshTrigger: Int,
    onOpenRepos: () -> Unit,
    onOpenDetails: (LoadedApkExtension, String?) -> Unit,
    onLanguagesAvailable: (List<String>) -> Unit,
    onLoadingChange: (Boolean) -> Unit = {},
) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val allInstalled by appState.extensionManager.loadedExtensions.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val listState = rememberLazyListState()

    val repos = remember(dbVersion, mediaType) {
        appState.sqlDelight.getExtensionRepos(mediaType, appState.extrasStore)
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

    LaunchedEffect(loadingRepos) {
        onLoadingChange(loadingRepos)
    }

    fun refreshRepos(isManual: Boolean) {
        scope.launch {
            loadingRepos = true
            try {
                if (isManual) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        appState.extensionManager.reloadAll()
                    }
                }
                val enabledRepos = repos.filter { it.enabled }
                if (enabledRepos.isEmpty()) {
                    remoteList = emptyList()
                    appState.refreshExtensionUpdatesCount()
                    if (isManual) {
                        appState.showMessage(
                            strings.getOrDefault("extensionStoresScreen.emptyLabel", "No extension stores added yet"),
                        )
                    }
                    return@launch
                }
                val all = mutableListOf<RemoteExtensionWithRepo>()
                var failedCount = 0
                enabledRepos.forEach { repo ->
                    runCatching {
                        all.addAll(
                            appState.extensionManager.repoService.fetchRepoExtensions(
                                repo,
                                forceRefresh = isManual,
                            ),
                        )
                    }.onFailure { err ->
                        failedCount++
                        appState.showMessage("Repo ${repo.name}: ${err.message}")
                    }
                }
                remoteList = all
                appState.refreshExtensionUpdatesCount()
                if (isManual && failedCount == 0) {
                    val currentInstalled = appState.extensionManager.loadedExtensions.value
                        .filter { it.mediaType == mediaType }
                        .associateBy { it.pkgName }
                    val pendingCount = all.count { rem ->
                        val ext = currentInstalled[rem.entry.pkg]
                        ext != null && rem.entry.code > ext.versionCode
                    }
                    val updatesLabel = strings.getOrDefault("ext_updates_pending", "Updates pending")
                    appState.showMessage("$updatesLabel: $pendingCount")
                }
            } finally {
                loadingRepos = false
            }
        }
    }

    LaunchedEffect(mediaType, repos.size, refreshTrigger) {
        refreshRepos(isManual = refreshTrigger > 0)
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
            Column(modifier = Modifier.fillMaxSize()) {
                if (loadingRepos) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                    val updateTitle = stringRes("ext_updates_pending", "Updates pending")
                                    Text(
                                        text = "$updateTitle (${updates.size})",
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
                            items(
                                updates,
                                key = { "upd_${it.repo.id}_${it.entry.pkg}" },
                            ) { remote ->
                                val ext = installedByPkg[remote.entry.pkg]
                                val isBusy = remote.entry.pkg in busyPkgs
                                val storeLabel = formatRepoDisplayName(
                                    remote.repo.name,
                                    remote.repo.indexUrl,
                                    mediaType,
                                )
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
                            items(
                                itemsForLang,
                                key = { "rem_${it.repo.id}_${it.entry.pkg}" },
                            ) { remote ->
                                val storeLabel = formatRepoDisplayName(
                                    remote.repo.name,
                                    remote.repo.indexUrl,
                                    mediaType,
                                )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtensionFlatRow(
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
                    ContentWarningLabel(isNsfw = true)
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
fun ExtensionPill(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .background(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
