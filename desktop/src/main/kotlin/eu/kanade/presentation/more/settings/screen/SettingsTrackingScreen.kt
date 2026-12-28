package eu.kanade.presentation.more.settings.screen

import androidx.compose.animation.animateColorAsState
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt


import eu.kanade.presentation.more.settings.screen.HighlightableSection
import eu.kanade.presentation.more.settings.screen.SettingsCategory
import eu.kanade.presentation.more.settings.screen.SettingsGroupBlock
import eu.kanade.presentation.more.settings.screen.formatBytes
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsPane
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackerStatusRow
import eu.kanade.presentation.more.settings.screen.TokenTrackerSection
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard

@Composable
internal fun TrackersSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var anilistToken by remember { mutableStateOf("") }
    var malCode by remember { mutableStateOf("") }
    var kitsuEmail by remember { mutableStateOf("") }
    var kitsuPass by remember { mutableStateOf("") }
    var shikimoriToken by remember { mutableStateOf("") }
    var bangumiToken by remember { mutableStateOf("") }
    var muUser by remember { mutableStateOf("") }
    var muPass by remember { mutableStateOf("") }
    var simklToken by remember { mutableStateOf("") }
    var traktToken by remember { mutableStateOf("") }
    var hikkaToken by remember { mutableStateOf("") }
    var comickToken by remember { mutableStateOf("") }
    var mangaBakaToken by remember { mutableStateOf("") }
    var komgaUrl by remember(settings.komgaUrl) { mutableStateOf(settings.komgaUrl) }
    var komgaUser by remember(settings.komgaUsername) { mutableStateOf(settings.komgaUsername) }
    var komgaPass by remember(settings.komgaPassword) { mutableStateOf(settings.komgaPassword) }
    var kavitaUrl by remember(settings.kavitaUrl) { mutableStateOf(settings.kavitaUrl) }
    var kavitaApiKey by remember(settings.kavitaApiKey) { mutableStateOf(settings.kavitaApiKey) }
    var kavitaUser by remember(settings.kavitaUsername) { mutableStateOf(settings.kavitaUsername) }
    var suwayomiUrl by remember(settings.suwayomiUrl) { mutableStateOf(settings.suwayomiUrl) }
    var suwayomiUser by remember(settings.suwayomiUsername) { mutableStateOf(settings.suwayomiUsername) }
    var suwayomiPass by remember(settings.suwayomiPassword) { mutableStateOf(settings.suwayomiPassword) }
    var jellyfinUrl by remember(settings.jellyfinUrl) { mutableStateOf(settings.jellyfinUrl) }
    var jellyfinApiKey by remember(settings.jellyfinApiKey) { mutableStateOf(settings.jellyfinApiKey) }
    var jellyfinUserId by remember(settings.jellyfinUserId) { mutableStateOf(settings.jellyfinUserId) }
    var jellyfinUser by remember(settings.jellyfinUsername) { mutableStateOf(settings.jellyfinUsername) }
    var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }

    Column {
        HighlightableSection("trackers_sync", highlightedKey) {
            Column {
                PreferenceGroupHeader(stringRes("pref_category_general", "General"))
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_update_manga_sync", "Update progress automatically"),
                    checked = settings.autoSyncTrackers,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoSyncTrackers = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_update_manga_on_mark_read", "Update progress when marked read/watched"),
                    checked = settings.autoUpdateMangaOnMarkRead,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(autoUpdateMangaOnMarkRead = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_track_on_add_library", "Open track menu on adding to library"),
                    checked = settings.trackOnAddLibrary,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackOnAddLibrary = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_next_episode_airing_time", "Show next episode airing time"),
                    checked = settings.showNextEpisodeAiringTime,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showNextEpisodeAiringTime = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_tracking_sync_enhanced", "Sync progress from enhanced trackers"),
                    checked = settings.trackingSyncEnhanced,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackingSyncEnhanced = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_smart_sync_tracker", "Smart sync seasons"),
                    checked = settings.smartSyncTracker,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(smartSyncTracker = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_cast", "Show cast & credits (TMDB)"),
                    checked = settings.showCastRow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showCastRow = v)) } },
                )
            }
        }
        HorizontalDivider()

        SettingsGroupBlock("AniList") {
            TrackerStatusRow(settings.anilistUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(anilistToken = "", anilistUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { eu.kanade.tachiyomi.ui.setting.track.TrackLoginActivity().openAuthorizationUrl(appState.aniListService.authUrl()) }) {
                    Text(stringRes("desktop_oauth_label", "OAuth"))
                }
                OutlinedTextField(
                    value = anilistToken,
                    onValueChange = { anilistToken = it },
                    label = { Text("AniList (${stringRes("desktop_api_key", "Token")})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.aniListService.fetchCurrentUser(anilistToken.trim())
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(anilistToken = anilistToken.trim(), anilistUsername = user))
                                }
                                anilistToken = ""
                                appState.showMessage("AniList: $user")
                            }.onFailure { appState.showMessage("AniList: ${it.message}") }
                        }
                    },
                    enabled = anilistToken.isNotBlank(),
                ) { Text(stringRes("action_ok", "OK")) }
            }
        }

        SettingsGroupBlock("MyAnimeList") {
            TrackerStatusRow(settings.malUsername.ifBlank { null }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(malAccessToken = "", malRefreshToken = "", malUsername = ""))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { eu.kanade.tachiyomi.ui.setting.track.TrackLoginActivity().openAuthorizationUrl(appState.malService.createAuthUrl()) }) {
                    Text(stringRes("desktop_oauth_label", "OAuth"))
                }
                OutlinedTextField(
                    value = malCode,
                    onValueChange = { malCode = it },
                    label = { Text("MAL (${stringRes("desktop_oauth_label", "OAuth")})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val tokens = appState.malService.exchangeCode(malCode.trim())
                                val user = appState.malService.getCurrentUser(tokens.accessToken)
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(malAccessToken = tokens.accessToken, malRefreshToken = tokens.refreshToken, malUsername = user))
                                }
                                malCode = ""
                                appState.showMessage("MAL: $user")
                            }.onFailure { appState.showMessage("MAL: ${it.message}") }
                        }
                    },
                    enabled = malCode.isNotBlank(),
                ) { Text(stringRes("action_ok", "OK")) }
            }
        }

        SettingsGroupBlock("Kitsu") {
            TrackerStatusRow(settings.kitsuUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(kitsuToken = "", kitsuUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kitsuEmail,
                    onValueChange = { kitsuEmail = it },
                    label = { Text(stringRes("username", "Email")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kitsuPass,
                    onValueChange = { kitsuPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.trackerManager.loginKitsu(kitsuEmail, kitsuPass)
                                kitsuPass = ""
                                appState.showMessage("Kitsu: $user")
                            }.onFailure { appState.showMessage("Kitsu error: ${it.message}") }
                        }
                    },
                    enabled = kitsuEmail.isNotBlank() && kitsuPass.isNotBlank(),
                ) { Text(stringRes("login", "Log in")) }
            }
        }

        SettingsGroupBlock("Shikimori") {
            TokenTrackerSection(
                connectedName = settings.shikimoriUsername.ifBlank {
                    if (settings.shikimoriToken.isNotBlank()) "Connected" else null
                },
                tokenInput = shikimoriToken,
                onTokenChange = { shikimoriToken = it },
                placeholder = "Shikimori Bearer token",
                onSave = {
                    val tok = shikimoriToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(shikimoriToken = tok, shikimoriUsername = "Shikimori")) }
                    shikimoriToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(shikimoriToken = "", shikimoriUsername = "")) } },
            )
        }

        SettingsGroupBlock("Bangumi") {
            TokenTrackerSection(
                connectedName = settings.bangumiUsername.ifBlank {
                    if (settings.bangumiToken.isNotBlank()) "Connected" else null
                },
                tokenInput = bangumiToken,
                onTokenChange = { bangumiToken = it },
                placeholder = "Bangumi Access token",
                onSave = {
                    val tok = bangumiToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(bangumiToken = tok, bangumiUsername = "Bangumi")) }
                    bangumiToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(bangumiToken = "", bangumiUsername = "")) } },
            )
        }

        SettingsGroupBlock("MangaUpdates") {
            TrackerStatusRow(settings.mangaUpdatesUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaUpdatesToken = "", mangaUpdatesUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = muUser,
                    onValueChange = { muUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = muPass,
                    onValueChange = { muPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.trackerManager.loginMangaUpdates(muUser, muPass)
                                muPass = ""
                                appState.showMessage("MangaUpdates: $user")
                            }.onFailure { appState.showMessage("MangaUpdates error: ${it.message}") }
                        }
                    },
                    enabled = muUser.isNotBlank() && muPass.isNotBlank(),
                ) { Text(stringRes("login", "Log in")) }
            }
        }

        SettingsGroupBlock("Simkl") {
            TokenTrackerSection(
                connectedName = settings.simklUsername.ifBlank {
                    if (settings.simklToken.isNotBlank()) "Connected" else null
                },
                tokenInput = simklToken,
                onTokenChange = { simklToken = it },
                placeholder = "Simkl Access token",
                onSave = {
                    val tok = simklToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(simklToken = tok, simklUsername = "Simkl")) }
                    simklToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(simklToken = "", simklUsername = "")) } },
            )
        }

        SettingsGroupBlock("Trakt") {
            TokenTrackerSection(
                connectedName = settings.traktUsername.ifBlank {
                    if (settings.traktToken.isNotBlank()) "Connected" else null
                },
                tokenInput = traktToken,
                onTokenChange = { traktToken = it },
                placeholder = "Trakt Access token",
                onSave = {
                    val tok = traktToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(traktToken = tok, traktUsername = "Trakt")) }
                    traktToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(traktToken = "", traktUsername = "")) } },
            )
        }

        SettingsGroupBlock("Hikka") {
            TokenTrackerSection(
                connectedName = settings.hikkaUsername.ifBlank {
                    if (settings.hikkaToken.isNotBlank()) "Connected" else null
                },
                tokenInput = hikkaToken,
                onTokenChange = { hikkaToken = it },
                placeholder = "Hikka Auth token",
                onSave = {
                    val tok = hikkaToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(hikkaToken = tok, hikkaUsername = "Hikka")) }
                    hikkaToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(hikkaToken = "", hikkaUsername = "")) } },
            )
        }

        SettingsGroupBlock("TMDB") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tmdbKey,
                    onValueChange = { tmdbKey = it },
                    label = { Text("TMDB ${stringRes("desktop_api_key", "API Key")} (v3)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(tmdbApiKey = tmdbKey.trim()), enableTmdb = tmdbKey.isNotBlank())
                        }
                        appState.refreshHomeTrends()
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Comick") {
            TokenTrackerSection(
                connectedName = settings.comickUsername.ifBlank {
                    if (settings.comickToken.isNotBlank()) "Connected" else null
                },
                tokenInput = comickToken,
                onTokenChange = { comickToken = it },
                placeholder = "Comick API token",
                onSave = {
                    val tok = comickToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(comickToken = tok, comickUsername = "Comick")) }
                    comickToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(comickToken = "", comickUsername = "")) } },
            )
        }

        SettingsGroupBlock("MangaBaka") {
            TokenTrackerSection(
                connectedName = settings.mangaBakaUsername.ifBlank {
                    if (settings.mangaBakaToken.isNotBlank()) "Connected" else null
                },
                tokenInput = mangaBakaToken,
                onTokenChange = { mangaBakaToken = it },
                placeholder = "MangaBaka Bearer token",
                onSave = {
                    val tok = mangaBakaToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaBakaToken = tok, mangaBakaUsername = "MangaBaka")) }
                    mangaBakaToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaBakaToken = "", mangaBakaUsername = "")) } },
            )
        }

        SettingsGroupBlock("Komga") {
            TrackerStatusRow(settings.komgaUsername.ifBlank { settings.komgaUrl.ifBlank { null } }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(komgaUrl = "", komgaUsername = "", komgaPassword = "")) }
            }
            OutlinedTextField(
                value = komgaUrl,
                onValueChange = { komgaUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:25600") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = komgaUser,
                    onValueChange = { komgaUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = komgaPass,
                    onValueChange = { komgaPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(komgaUrl = komgaUrl.trim().trimEnd('/'), komgaUsername = komgaUser.trim(), komgaPassword = komgaPass))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = komgaUrl.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Kavita") {
            TrackerStatusRow(settings.kavitaUsername.ifBlank { settings.kavitaUrl.ifBlank { null } }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(kavitaUrl = "", kavitaApiKey = "", kavitaUsername = "")) }
            }
            OutlinedTextField(
                value = kavitaUrl,
                onValueChange = { kavitaUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:5000") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kavitaUser,
                    onValueChange = { kavitaUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kavitaApiKey,
                    onValueChange = { kavitaApiKey = it },
                    label = { Text("OPDS / ${stringRes("desktop_api_key", "API Key")}") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(kavitaUrl = kavitaUrl.trim().trimEnd('/'), kavitaApiKey = kavitaApiKey.trim(), kavitaUsername = kavitaUser.trim().ifBlank { "Kavita" }))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = kavitaUrl.isNotBlank() && kavitaApiKey.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Suwayomi") {
            TrackerStatusRow(settings.suwayomiUsername.ifBlank { settings.suwayomiUrl.ifBlank { null } }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(suwayomiUrl = "", suwayomiUsername = "", suwayomiPassword = ""))
                }
            }
            OutlinedTextField(
                value = suwayomiUrl,
                onValueChange = { suwayomiUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:4567") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = suwayomiUser,
                    onValueChange = { suwayomiUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = suwayomiPass,
                    onValueChange = { suwayomiPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(suwayomiUrl = suwayomiUrl.trim().trimEnd('/'), suwayomiUsername = suwayomiUser.trim().ifBlank { "Suwayomi" }, suwayomiPassword = suwayomiPass))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = suwayomiUrl.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Jellyfin") {
            TrackerStatusRow(settings.jellyfinUsername.ifBlank { settings.jellyfinUrl.ifBlank { null } }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(jellyfinUrl = "", jellyfinApiKey = "", jellyfinUserId = "", jellyfinUsername = ""))
                }
            }
            OutlinedTextField(
                value = jellyfinUrl,
                onValueChange = { jellyfinUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:8096") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = jellyfinApiKey,
                    onValueChange = { jellyfinApiKey = it },
                    label = { Text(stringRes("desktop_api_key", "API Key")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = jellyfinUserId,
                    onValueChange = { jellyfinUserId = it },
                    label = { Text(stringRes("desktop_user_id", "User ID")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = jellyfinUser,
                    onValueChange = { jellyfinUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(jellyfinUrl = jellyfinUrl.trim().trimEnd('/'), jellyfinApiKey = jellyfinApiKey.trim(), jellyfinUserId = jellyfinUserId.trim(), jellyfinUsername = jellyfinUser.trim().ifBlank { "Jellyfin" }))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = jellyfinUrl.isNotBlank() && jellyfinApiKey.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }
    }
}



@Composable
internal fun TrackerStatusRow(username: String?, onLogout: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = username ?: stringRes("off", "Not logged in"),
            fontWeight = FontWeight.SemiBold,
            color = if (username != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (username != null) {
            OutlinedButton(onClick = onLogout) { Text(stringRes("logout", "Log out")) }
        }
    }
}



@Composable
internal fun TokenTrackerSection(
    connectedName: String?,
    tokenInput: String,
    onTokenChange: (String) -> Unit,
    placeholder: String,
    onSave: () -> Unit,
    onLogout: () -> Unit,
) {
    TrackerStatusRow(connectedName, onLogout)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = tokenInput,
            onValueChange = onTokenChange,
            label = { Text(placeholder) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onSave, enabled = tokenInput.isNotBlank()) { Text(stringRes("action_save", "Save")) }
    }
}


