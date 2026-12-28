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
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeExtensionDetailsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.details.AnimeSourcePreferencesScreen
import eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaExtensionDetailsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaSourcePreferencesScreen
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionDetailsScreen(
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
        eu.kanade.presentation.browse.anime.components.BrowseSourceSimpleToolbar(
            title = stringRes("label_extension_info", "Extension info"),
            navigateUp = onBack,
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
                        if (!ext.sha256Fingerprint.isNullOrBlank()) {
                            Text(
                                text = "SHA-256: ${ext.sha256Fingerprint.take(16)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        runCatching {
                                            Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                                StringSelection(ext.sha256Fingerprint),
                                                null,
                                            )
                                            appState.showMessage(
                                                strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                            )
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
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
                    val isMangaOnly = ext.mangaSources.isNotEmpty() && ext.animeSources.isEmpty()
                    val animeVm = remember(ext) { AnimeExtensionDetailsViewModel(appState.extensionManager, ext) }
                    val mangaVm = remember(ext) { MangaExtensionDetailsViewModel(appState.extensionManager, ext) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isMangaOnly) {
                                    mangaVm.setTrusted(!isTrusted)
                                } else {
                                    animeVm.setTrusted(!isTrusted)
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
        val animeSrc = appState.extensionManager.getAnimeSource(srcId)
        val mangaSrc = appState.extensionManager.getMangaSource(srcId)
        if (mangaSrc != null && animeSrc == null) {
            MangaSourcePreferencesScreen(
                sourceName = name,
                mangaSource = mangaSrc,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { prefsSourceId = null },
            )
        } else if (animeSrc != null) {
            AnimeSourcePreferencesScreen(
                sourceName = name,
                animeSource = animeSrc,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { prefsSourceId = null },
            )
        } else {
            SourcePreferencesDialog(
                sourceName = name,
                animeSource = animeSrc,
                mangaSource = mangaSrc,
                prefsContext = prefsContext,
                appState = appState,
                onDismiss = { prefsSourceId = null },
            )
        }
    }
}

