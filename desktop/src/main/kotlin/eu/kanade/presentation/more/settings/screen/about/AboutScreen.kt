package eu.kanade.presentation.more.settings.screen.about

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CastSendMode
import com.animetail.desktop.core.DataSaverMode
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.DiscordAccountProfile
import com.animetail.desktop.core.DohProviderOption
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.PlayerTapAction
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.BackupPreview
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.rememberSupportedAppLanguages
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.network.LibraryCsvExporter
import com.animetail.desktop.network.testFlareSolverr
import com.animetail.desktop.player.LibMpvLoader
import com.animetail.desktop.player.MpvConfigEditorDialog
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.AppUpdateRelease
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EditTextPreferenceWidget
import com.animetail.desktop.ui.components.ListPreferenceWidget
import com.animetail.desktop.ui.components.LogoHeader
import com.animetail.desktop.ui.components.PreferenceGroupHeader
import com.animetail.desktop.ui.components.SliderPreferenceWidget
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.TextPreferenceWidget
import com.animetail.desktop.ui.components.formatRelativeDateTime
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickDirectoryAsync
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.palerSurface
import com.animetail.desktop.ui.theme.resolveColorScheme
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.HighlightableSection
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.SettingsCategory
import eu.kanade.presentation.more.settings.screen.SettingsGroupBlock
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.about.OpenSourceLicensesDialog
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.formatBytes
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.feature.support.SupportUsScreen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.VolunteerActivism
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
import tachiyomi.presentation.core.components.LinkIcon
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import tachiyomi.presentation.core.components.material.Button as CoreButton
import tachiyomi.presentation.core.components.material.TextButton as CoreTextButton

@Composable
internal fun AboutSettingsPane(appState: DesktopAppState, highlightedKey: String?) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val libMpvStatus = remember { LibMpvLoader.load() }
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<AppUpdateRelease?>(null) }
    var showLicenses by remember { mutableStateOf(false) }
    var showSupportUs by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    if (showSupportUs) {
        SupportUsScreen(onBack = { showSupportUs = false })
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Column {
                    LogoHeader()
                    HighlightableSection("about_updates", highlightedKey) {
                        Column {
                            TextPreferenceWidget(
                                title = stringRes("version", "Version"),
                                subtitle = "${DesktopAppState.APP_VERSION} (Compose / Kotlin JVM)",
                                onClick = {
                                    val info = buildDebugInfoText(appState)
                                    runCatching {
                                        val clip = Toolkit.getDefaultToolkit().systemClipboard
                                        clip.setContents(StringSelection(info), null)
                                    }
                                    val copiedMsg = strings.getOrDefault(
                                        "action_copy_to_clipboard",
                                        "Debug info copied",
                                    )
                                    appState.showMessage(copiedMsg)
                                },
                            )
                            val loadingTitle = stringRes("loading", "Checking for updates…")
                            val checkTitle = stringRes("check_for_updates", "Check for updates")
                            val updateTitle = if (checkingUpdate) loadingTitle else checkTitle
                            TextPreferenceWidget(
                                title = updateTitle,
                                subtitle = "GitHub Releases",
                                onClick = {
                                    if (!checkingUpdate) {
                                        scope.launch {
                                            checkingUpdate = true
                                            appState.checkAppUpdate()
                                                .onSuccess { rel ->
                                                    if (rel != null) {
                                                        availableRelease = rel
                                                    } else {
                                                        val msgKey = "update_check_no_new_updates"
                                                        val msgDef = "No new updates available"
                                                        val noUpdMsg = strings.getOrDefault(msgKey, msgDef)
                                                        appState.showMessage(noUpdMsg)
                                                    }
                                                }
                                                .onFailure { err ->
                                                    appState.showMessage("Error: ${err.message}")
                                                }
                                            checkingUpdate = false
                                        }
                                    }
                                },
                            )
                            TextPreferenceWidget(
                                title = stringRes("whats_new", "What's new"),
                                subtitle = stringRes("desktop_changelog", "Changelog"),
                                icon = Icons.Default.NewReleases,
                                onClick = {
                                    openUrlInBrowser("https://github.com/Animetailapp/Animetail/releases")
                                },
                            )
                            TextPreferenceWidget(
                                title = stringRes("pref_onboarding_guide", "Run setup guide"),
                                subtitle = stringRes("getting_started_guide", "Getting started guide"),
                                onClick = {
                                    appState.settingsStore.update { it.copy(onboardingCompleted = false) }
                                },
                            )
                        }
                    }

                    TextPreferenceWidget(
                        title = stringRes("label_data_storage", "Data directory"),
                        subtitle = appState.paths.rootDir.absolutePath,
                        onClick = {
                            runCatching {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                    StringSelection(appState.paths.rootDir.absolutePath),
                                    null,
                                )
                            }
                            appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                        },
                    )
                    TextPreferenceWidget(
                        title = "libmpv",
                        subtitle = libMpvStatus.fold(
                            onSuccess = { "${it.version} (${it.source})" },
                            onFailure = { it.message ?: "Unavailable" },
                        ),
                        onClick = {},
                    )

                    HorizontalDivider()
                    HighlightableSection("about_licenses", highlightedKey) {
                        Column {
                            TextPreferenceWidget(
                                title = stringRes("help_translate", "Help translate"),
                                onClick = { openUrlInBrowser("https://aniyomi.org/docs/contribute#translation") },
                            )
                            TextPreferenceWidget(
                                title = stringRes("label_support_us", "Support us"),
                                icon = MaterialSymbols.Rounded.VolunteerActivism,
                                onClick = { showSupportUs = true },
                            )
                            TextPreferenceWidget(
                                title = stringRes("desktop_licenses", "Open-source licenses"),
                                subtitle = "Kotlin, Compose, libmpv, OkHttp, Jsoup, Coil, SQLite JDBC",
                                onClick = { showLicenses = true },
                            )
                            TextPreferenceWidget(
                                title = stringRes("privacy_policy", "Privacy policy"),
                                onClick = { openUrlInBrowser("https://aniyomi.org/privacy/") },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            ) {
                                LinkIcon(
                                    label = stringRes("desktop_website", "Website"),
                                    icon = Icons.Default.Public,
                                    url = "https://akiled.org",
                                )
                                LinkIcon(
                                    label = stringRes("desktop_discord", "Discord"),
                                    icon = SimpleIcons.Discord,
                                    url = "https://discord.gg/F32UjdJZrR",
                                )
                                LinkIcon(
                                    label = "GitHub",
                                    icon = SimpleIcons.Github,
                                    url = "https://github.com/Animetailapp/Animetail",
                                )
                            }
                        }
                    }
                }
            }
        }
        DesktopVerticalScrollbar(listState)
    }

    availableRelease?.let { rel ->
        val notesScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { availableRelease = null },
            title = { Text(rel.title) },
            text = {
                Box(modifier = Modifier.heightIn(max = 360.dp)) {
                    Column(modifier = Modifier.verticalScroll(notesScroll).padding(end = 10.dp)) {
                        Text(rel.versionTag, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(rel.notes, style = MaterialTheme.typography.bodySmall)
                    }
                    DesktopVerticalScrollbar(notesScroll)
                }
            },
            dismissButton = {
                CoreTextButton(onClick = { availableRelease = null }) { Text(stringRes("action_cancel", "Later")) }
            },
            confirmButton = {
                CoreButton(
                    onClick = {
                        openUrlInBrowser(rel.releaseUrl)
                        availableRelease = null
                    },
                ) { Text(stringRes("action_download", "Download")) }
            },
        )
    }

    if (showLicenses) {
        OpenSourceLicensesDialog(onDismiss = { showLicenses = false })
    }
}
