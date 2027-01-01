package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopAutoTrackState
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.track.TrackerOAuthHelper
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.ui.setting.track.TrackLoginActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

private sealed interface TrackerSettingsDialog {
    data class Credentials(val tracker: Tracker, val userLabel: String) : TrackerSettingsDialog
    data class OAuthToken(val tracker: Tracker, val authUrl: String?, val isMalCode: Boolean = false) : TrackerSettingsDialog
    data class ApiKey(val tracker: Tracker) : TrackerSettingsDialog
    data class ServerConfig(val tracker: Tracker) : TrackerSettingsDialog
    data class Logout(val tracker: Tracker) : TrackerSettingsDialog
}

/**
 * 1:1 Android `SettingsTrackingScreen` using `PreferenceScreen`, `TrackingPreferenceWidget`,
 * and real `TrackLogoIcon` rows. Clicking a row opens login or logout directly.
 */
@Composable
internal fun TrackersSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val tm = appState.androidTrackerManager
    var dialog by remember { mutableStateOf<TrackerSettingsDialog?>(null) }

    dialog?.let { d ->
        when (d) {
            is TrackerSettingsDialog.Credentials -> CredentialsLoginDialog(appState, d.tracker, d.userLabel) { dialog = null }
            is TrackerSettingsDialog.OAuthToken -> OAuthTokenLoginDialog(appState, d.tracker, d.authUrl, d.isMalCode) { dialog = null }
            is TrackerSettingsDialog.ApiKey -> TmdbApiKeyDialog(appState, d.tracker, settings.tmdbApiKey) { dialog = null }
            is TrackerSettingsDialog.ServerConfig -> ServerTrackerLoginDialog(appState, d.tracker, settings) { dialog = null }
            is TrackerSettingsDialog.Logout -> TrackerLogoutDialog(appState, d.tracker) { dialog = null }
        }
    }

    fun trackerRow(
        tracker: Tracker,
        isEnhanced: Boolean = false,
        onLogin: () -> Unit,
    ): Preference.PreferenceItem.TrackerPreference {
        val loggedIn = when (tracker.id) {
            TrackerManager.TMDB -> settings.tmdbApiKey.isNotBlank()
            else -> tracker.isLoggedIn
        }
        val display = when (tracker.id) {
            TrackerManager.TMDB -> if (settings.tmdbApiKey.isNotBlank()) "TMDB" else ""
            else -> tracker.getDisplayUsername()
        }
        return Preference.PreferenceItem.TrackerPreference(
            tracker = tracker,
            isLoggedIn = loggedIn,
            displayUsername = display,
            isEnhanced = isEnhanced,
            login = onLogin,
            logout = { dialog = TrackerSettingsDialog.Logout(tracker) },
        )
    }

    val emailLabel = stringRes("email", "Email")
    val usernameLabel = stringRes("username", "Username")
    val serviceItems = listOf(
        trackerRow(tm.mangaBaka) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.mangaBaka,
                TrackerOAuthHelper.buildAuthUrl(com.animetail.desktop.data.TrackerIds.MANGA_BAKA),
            )
        },
        trackerRow(tm.myAnimeList) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.myAnimeList,
                appState.malService.createAuthUrl(),
                isMalCode = true,
            )
        },
        trackerRow(tm.aniList) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.aniList,
                appState.aniListService.authUrl(),
            )
        },
        trackerRow(tm.kitsu) {
            dialog = TrackerSettingsDialog.Credentials(tm.kitsu, emailLabel)
        },
        trackerRow(tm.mangaUpdates) {
            dialog = TrackerSettingsDialog.Credentials(tm.mangaUpdates, usernameLabel)
        },
        trackerRow(tm.shikimori) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.shikimori,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.SHIKIMORI),
            )
        },
        trackerRow(tm.bangumi) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.bangumi,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.BANGUMI),
            )
        },
        trackerRow(tm.simkl) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.simkl,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.SIMKL),
            )
        },
        trackerRow(tm.tmdb) { dialog = TrackerSettingsDialog.ApiKey(tm.tmdb) },
        trackerRow(tm.trakt) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.trakt,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.TRAKT),
            )
        },
        trackerRow(tm.hikka) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.hikka,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.HIKKA),
            )
        },
        trackerRow(tm.comick) {
            dialog = TrackerSettingsDialog.OAuthToken(
                tm.comick,
                TrackerOAuthHelper.buildAuthUrl(TrackerManager.COMICK),
            )
        },
        Preference.PreferenceItem.InfoPreference(
            stringRes(
                "tracking_info",
                "One-way sync to update progress in tracking services. Click a service row to log in or log out.",
            ),
        ),
    )

    val enhancedItems = listOf(
        trackerRow(tm.komga, isEnhanced = true) { dialog = TrackerSettingsDialog.ServerConfig(tm.komga) },
        trackerRow(tm.kavita, isEnhanced = true) { dialog = TrackerSettingsDialog.ServerConfig(tm.kavita) },
        trackerRow(tm.suwayomi, isEnhanced = true) { dialog = TrackerSettingsDialog.ServerConfig(tm.suwayomi) },
        trackerRow(tm.jellyfin, isEnhanced = true) { dialog = TrackerSettingsDialog.ServerConfig(tm.jellyfin) },
        Preference.PreferenceItem.InfoPreference(
            stringRes(
                "enhanced_tracking_info",
                "Services providing enhanced tracking features for self-hosted servers.",
            ),
        ),
    )

    val autoTrackEntries = DesktopAutoTrackState.entries.associateWith {
        stringRes(it.stringKey, it.fallback)
    }
    val items = listOf(
        rememberSwitchPref(
            key = "pref_auto_update_manga_sync",
            checked = settings.autoSyncTrackers,
            title = stringRes("pref_auto_update_manga_sync", "Update progress automatically"),
            onSet = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoSyncTrackers = v)) } },
        ),
        rememberSwitchPref(
            key = "pref_track_on_add_library",
            checked = settings.trackOnAddLibrary,
            title = stringRes("pref_track_on_add_library", "Track when adding to library"),
            onSet = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackOnAddLibrary = v)) } },
        ),
        rememberSwitchPref(
            key = "pref_show_next_episode_airing_time",
            checked = settings.showNextEpisodeAiringTime,
            title = stringRes("pref_show_next_episode_airing_time", "Show next episode airing time"),
            onSet = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showNextEpisodeAiringTime = v)) } },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.autoUpdateTrackOnMarkReadState,
            entries = autoTrackEntries,
            title = stringRes("pref_auto_update_manga_on_mark_read", "Update progress when marked read/watched"),
            onValueChanged = { state ->
                appState.settingsStore.update {
                    it.copy(
                        libraryExtra = it.libraryExtra.copy(
                            autoUpdateTrackOnMarkReadState = state,
                            autoUpdateMangaOnMarkRead = state == DesktopAutoTrackState.ALWAYS,
                        ),
                    )
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_tracking_sync_enhanced",
            checked = settings.trackingSyncEnhanced,
            title = stringRes("pref_tracking_sync_enhanced", "Sync progress from enhanced trackers"),
            onSet = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackingSyncEnhanced = v)) } },
        ),
        rememberSwitchPref(
            key = "pref_smart_sync_tracker",
            checked = settings.smartSyncTracker,
            title = stringRes("pref_smart_sync_tracker", "Smart sync seasons"),
            subtitle = stringRes("pref_smart_sync_tracker_summary", "Sync season progress intelligently across trackers"),
            onSet = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(smartSyncTracker = v)) } },
        ),
        Preference.PreferenceGroup(
            title = stringRes("services", "Services"),
            preferenceItems = serviceItems,
        ),
        Preference.PreferenceGroup(
            title = stringRes("enhanced_services", "Enhanced services"),
            preferenceItems = enhancedItems,
        ),
    )

    PreferenceScreen(items = items)
}

@Composable
private fun CredentialsLoginDialog(
    appState: DesktopAppState,
    tracker: Tracker,
    userLabel: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf(tracker.getUsername()) }
    var pass by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("login_title", "Log in to %s", tracker.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text(userLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !processing && user.isNotBlank() && pass.isNotBlank(),
                onClick = {
                    scope.launch {
                        processing = true
                        runCatching {
                            when (tracker.id) {
                                TrackerManager.KITSU -> appState.trackerManager.loginKitsu(user.trim(), pass)
                                TrackerManager.MANGA_UPDATES -> appState.trackerManager.loginMangaUpdates(user.trim(), pass)
                                else -> {
                                    tracker.login(user.trim(), pass)
                                    tracker.name
                                }
                            }
                        }.onSuccess { logged ->
                            appState.showMessage("${tracker.name}: $logged")
                            onDismiss()
                        }.onFailure { err ->
                            appState.showMessage("${tracker.name}: ${err.message}")
                        }
                        processing = false
                    }
                },
            ) {
                Text(stringRes(if (processing) "loading" else "login", if (processing) "Loading..." else "Log in"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun OAuthTokenLoginDialog(
    appState: DesktopAppState,
    tracker: Tracker,
    authUrl: String?,
    isMalCode: Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }

    LaunchedEffect(tracker.id) {
        TrackerOAuthHelper.authCompleted.collect { completedId ->
            if (completedId == tracker.id) onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("login_title", "Log in to %s", tracker.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!authUrl.isNullOrBlank()) {
                    Button(
                        onClick = { TrackLoginActivity().openAuthorizationUrl(authUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringRes("action_open_in_browser", "Open in browser"))
                    }
                    Text(
                        text = "Autoriza en tu navegador y Animetail se conectará automáticamente (sin pegar código).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = {
                        Text(
                            if (isMalCode || tracker.id != TrackerManager.ANILIST) {
                                "Authorization code / animetail:// URL"
                            } else {
                                "${tracker.name} token"
                            },
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !processing && token.isNotBlank(),
                onClick = {
                    val trimmed = TrackerOAuthHelper.extractCodeOrToken(token)
                    scope.launch {
                        processing = true
                        runCatching {
                            when (tracker.id) {
                                TrackerManager.ANILIST -> {
                                    val user = appState.aniListService.fetchCurrentUser(trimmed)
                                    appState.settingsStore.update {
                                        it.copy(appExtra = it.appExtra.copy(anilistToken = trimmed, anilistUsername = user))
                                    }
                                    user
                                }
                                TrackerManager.MY_ANIME_LIST -> {
                                    val tokens = appState.malService.exchangeCode(trimmed)
                                    val user = appState.malService.getCurrentUser(tokens.accessToken)
                                    appState.settingsStore.update {
                                        it.copy(
                                            appExtra = it.appExtra.copy(
                                                malAccessToken = tokens.accessToken,
                                                malRefreshToken = tokens.refreshToken,
                                                malUsername = user,
                                            ),
                                        )
                                    }
                                    user
                                }
                                else -> {
                                    val accessToken = TrackerOAuthHelper.exchangeCodeForToken(
                                        client = appState.networkHelper.client,
                                        trackerId = tracker.id,
                                        rawInput = token,
                                    )
                                    tracker.saveCredentials(tracker.name, accessToken)
                                    tracker.name
                                }
                            }
                        }.onSuccess { logged ->
                            appState.showMessage("${tracker.name}: $logged")
                            onDismiss()
                        }.onFailure { err ->
                            appState.showMessage("${tracker.name}: ${err.message}")
                        }
                        processing = false
                    }
                },
            ) {
                Text(stringRes(if (processing) "loading" else "login", if (processing) "Loading..." else "Log in"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun TmdbApiKeyDialog(
    appState: DesktopAppState,
    tracker: Tracker,
    currentKey: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var apiKey by remember { mutableStateOf(currentKey) }
    var processing by remember { mutableStateOf(false) }
    val loginSuccessMsg = stringRes("login_success", "Logged in")
    val loginErrorMsg = strings.getOrDefault("login_error", "Login failed")
    val logoutSuccessMsg = stringRes("logout_success", "Logged out")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("login_title", "Log in to %s", tracker.name)) },
        text = {
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text(stringRes("pref_sync_api_key", "TMDB API Key (v3)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                enabled = !processing && apiKey.isNotBlank(),
                onClick = {
                    val clean = apiKey.trim()
                    scope.launch {
                        processing = true
                        val ok = runCatching {
                            withContext(Dispatchers.IO) {
                                val req = Request.Builder()
                                    .url("https://api.themoviedb.org/3/configuration?api_key=$clean")
                                    .get()
                                    .build()
                                appState.networkHelper.client.newCall(req).execute().use { resp ->
                                    resp.isSuccessful && resp.body.string().contains("images")
                                }
                            }
                        }.getOrDefault(false)
                        if (ok) {
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(tmdbApiKey = clean), enableTmdb = true)
                            }
                            appState.refreshHomeTrends()
                            appState.showMessage(loginSuccessMsg)
                            onDismiss()
                        } else {
                            appState.showMessage(loginErrorMsg)
                        }
                        processing = false
                    }
                },
            ) {
                Text(stringRes(if (processing) "loading" else "action_save", if (processing) "Loading..." else "Save"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentKey.isNotBlank()) {
                    TextButton(
                        onClick = {
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(tmdbApiKey = ""), enableTmdb = false)
                            }
                            tracker.logout()
                            appState.showMessage(logoutSuccessMsg)
                            onDismiss()
                        },
                    ) {
                        Text(
                            stringRes("action_delete", "Delete"),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
            }
        },
    )
}

@Composable
private fun ServerTrackerLoginDialog(
    appState: DesktopAppState,
    tracker: Tracker,
    settings: AppSettings,
    onDismiss: () -> Unit,
) {
    val initUrl = when (tracker.id) {
        TrackerManager.KOMGA -> settings.komgaUrl
        TrackerManager.KAVITA -> settings.kavitaUrl
        TrackerManager.SUWAYOMI -> settings.suwayomiUrl
        TrackerManager.JELLYFIN -> settings.jellyfinUrl
        else -> ""
    }
    val initUser = when (tracker.id) {
        TrackerManager.KOMGA -> settings.komgaUsername
        TrackerManager.KAVITA -> settings.kavitaUsername
        TrackerManager.SUWAYOMI -> settings.suwayomiUsername
        TrackerManager.JELLYFIN -> settings.jellyfinUsername
        else -> ""
    }
    var url by remember { mutableStateOf(initUrl) }
    var user by remember { mutableStateOf(initUser) }
    var secret by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf(settings.jellyfinUserId) }
    val serverLoginSuccessMsg = stringRes("login_success", "Logged in")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("login_title", "Log in to %s", tracker.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringRes("desktop_server_url", "Server URL")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = {
                        Text(
                            if (tracker.id == TrackerManager.KAVITA || tracker.id == TrackerManager.JELLYFIN) {
                                stringRes("desktop_api_key", "API Key")
                            } else {
                                stringRes("password", "Password")
                            },
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (tracker.id == TrackerManager.JELLYFIN) {
                    OutlinedTextField(
                        value = userId,
                        onValueChange = { userId = it },
                        label = { Text(stringRes("desktop_user_id", "User ID")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = url.isNotBlank(),
                onClick = {
                    val cleanUrl = url.trim().trimEnd('/')
                    val cleanUser = user.trim().ifBlank { tracker.name }
                    appState.settingsStore.update {
                        when (tracker.id) {
                            TrackerManager.KOMGA -> it.copy(
                                appExtra = it.appExtra.copy(komgaUrl = cleanUrl, komgaUsername = cleanUser, komgaPassword = secret),
                            )
                            TrackerManager.KAVITA -> it.copy(
                                appExtra = it.appExtra.copy(kavitaUrl = cleanUrl, kavitaUsername = cleanUser, kavitaApiKey = secret.trim()),
                            )
                            TrackerManager.SUWAYOMI -> it.copy(
                                appExtra = it.appExtra.copy(suwayomiUrl = cleanUrl, suwayomiUsername = cleanUser, suwayomiPassword = secret),
                            )
                            TrackerManager.JELLYFIN -> it.copy(
                                appExtra = it.appExtra.copy(
                                    jellyfinUrl = cleanUrl,
                                    jellyfinUsername = cleanUser,
                                    jellyfinApiKey = secret.trim(),
                                    jellyfinUserId = userId.trim(),
                                ),
                            )
                            else -> it
                        }
                    }
                    appState.showMessage(serverLoginSuccessMsg)
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
private fun TrackerLogoutDialog(
    appState: DesktopAppState,
    tracker: Tracker,
    onDismiss: () -> Unit,
) {
    val logoutSuccessMsg = stringRes("logout_success", "Logged out")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringRes("logout_title", "Log out from %s?", tracker.name),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(modifier = Modifier.weight(1f), onClick = onDismiss) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    onClick = {
                        if (tracker.id == TrackerManager.TMDB) {
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(tmdbApiKey = ""), enableTmdb = false)
                            }
                        } else {
                            tracker.logout()
                        }
                        appState.showMessage(logoutSuccessMsg)
                        onDismiss()
                    },
                ) { Text(stringRes("logout", "Log out")) }
            }
        },
    )
}
