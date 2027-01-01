package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonEntry
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreen
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorScreenState
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreenModel
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorCreateFileDialog
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorDeleteFileDialog
import eu.kanade.presentation.more.settings.screen.player.editor.components.EditorScreen
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Code
import mihon.icons.materialsymbols.rounded.EditNote
import tachiyomi.presentation.core.icons.CustomIcons
import tachiyomi.presentation.core.icons.Magnet

internal enum class PlayerSettingsSection(
    val titleKey: String,
    val titleFallback: String,
    val subtitleKey: String,
    val subtitleFallback: String,
    val icon: ImageVector,
) {
    INTERNAL(
        "pref_player_internal",
        "Internal player",
        "pref_player_internal_summary",
        "Progress, orientation, controls, hosters, cache, cast",
        Icons.Outlined.PlayCircleOutline,
    ),
    GESTURES(
        "pref_player_gestures",
        "Gestures",
        "pref_player_gestures_summary",
        "Sliders, seeking, double tap, media controls",
        Icons.Outlined.Gesture,
    ),
    DECODER(
        "pref_player_decoder",
        "Decoder",
        "pref_player_decoder_summary",
        "Hardware decoding, gpu-next, debanding, yuv420p",
        Icons.Outlined.Memory,
    ),
    SUBTITLE(
        "pref_player_subtitle",
        "Subtitle",
        "pref_player_subtitle_summary",
        "Preferred languages, whitelist, blacklist",
        Icons.Outlined.Subtitles,
    ),
    AUDIO(
        "pref_player_audio",
        "Audio",
        "pref_player_audio_summary",
        "Languages, pitch correction, channels, boost",
        Icons.Outlined.Audiotrack,
    ),
    CUSTOM_BUTTON(
        "pref_player_custom_button",
        "Custom buttons",
        "pref_player_custom_button_summary",
        "Custom player actions",
        Icons.Outlined.Terminal,
    ),
    EDITOR(
        "pref_player_editor",
        "MPV editor",
        "pref_player_editor_summary",
        "Edit mpv.conf, input.conf and scripts",
        MaterialSymbols.Rounded.EditNote,
    ),
    TORRENTS(
        "pref_player_torrents",
        "Torrents",
        "pref_player_torrents_summary",
        "TorrServer, trackers, proxy",
        CustomIcons.Magnet,
    ),
    ADVANCED(
        "pref_player_advanced",
        "Advanced",
        "pref_player_advanced_summary",
        "User files, mpv.conf, input.conf, OP/ED detection",
        MaterialSymbols.Rounded.Code,
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSettingsMainMenu(
    onSelectSection: (PlayerSettingsSection) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(PlayerSettingsSection.entries) { section ->
            TextPreferenceWidget(
                title = stringRes(section.titleKey, section.titleFallback),
                subtitle = stringRes(section.subtitleKey, section.subtitleFallback),
                icon = section.icon,
                onPreferenceClick = { onSelectSection(section) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSettingsDetailPane(
    appState: DesktopAppState,
    settings: AppSettings,
    section: PlayerSettingsSection,
    highlightedKey: String?,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val hasOwnTopBar = section == PlayerSettingsSection.CUSTOM_BUTTON || section == PlayerSettingsSection.EDITOR
        if (!hasOwnTopBar) {
            TopAppBar(
                title = {
                    Text(
                        text = stringRes(section.titleKey, section.titleFallback),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringRes("action_cancel", "Back"),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
        when (section) {
            PlayerSettingsSection.INTERNAL -> {
                PreferenceScreen(
                    items = playerSettingsPlayerItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.GESTURES -> {
                PreferenceScreen(
                    items = playerSettingsGesturesItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.DECODER -> {
                PreferenceScreen(
                    items = playerSettingsDecoderItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.SUBTITLE -> {
                PreferenceScreen(
                    items = playerSettingsSubtitleItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.AUDIO -> {
                PreferenceScreen(
                    items = playerSettingsAudioItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.CUSTOM_BUTTON -> {
                val vm = remember(appState) {
                    val initial = appState.sqlDelight.getCustomButtons().map { btn ->
                        CustomButtonEntry(
                            id = btn.id,
                            name = btn.name,
                            isFavorite = btn.isFavorite,
                            content = btn.content,
                            longPressContent = btn.longPressContent,
                            onStartup = btn.onStartup,
                        )
                    }
                    PlayerSettingsCustomButtonScreenModel(
                        initialButtons = initial,
                        onPersist = { updated ->
                            val existingById = appState.sqlDelight.getCustomButtons().associateBy { it.id }
                            val existingIds = existingById.keys
                            val keptIds = updated.map { it.id }.toSet()
                            (existingIds - keptIds).forEach { appState.sqlDelight.deleteCustomButtonById(it) }
                            updated.forEachIndexed { idx, entry ->
                                appState.sqlDelight.upsertCustomButton(
                                    btn = CustomButtonItem(
                                        id = if (entry.id in existingIds) entry.id else 0L,
                                        name = entry.name,
                                        isFavorite = entry.isFavorite,
                                        sortIndex = idx.toLong(),
                                        content = entry.content,
                                        longPressContent = entry.longPressContent,
                                        onStartup = entry.onStartup,
                                    ),
                                    previousName = existingById[entry.id]?.name,
                                )
                            }
                            appState.sqlDelight.triggerRefresh()
                        },
                    )
                }
                PlayerSettingsCustomButtonScreen(
                    screenModel = vm,
                    navigateUp = onBack,
                )
            }

            PlayerSettingsSection.EDITOR -> {
                val configDir = remember(appState.paths.rootDir) {
                    MpvConfigManager.mpvConfigDir(appState.paths.rootDir)
                }
                val editorVm = remember(configDir) {
                    PlayerSettingsEditorScreenModel(configDir)
                }
                val editorState by editorVm.state.collectAsState()
                EditorScreen(
                    state = editorState,
                    onSelectType = editorVm::selectType,
                    onClickCreate = { editorVm.setCreateDialogVisible(true) },
                    onClickFile = {
                        appState.push(DesktopRoute.MpvEditor)
                    },
                    onClickDelete = { item -> editorVm.setDeleteTarget(item) },
                    navigateUp = onBack,
                )
                val successState = editorState as? PlayerEditorScreenState.Success
                if (successState?.showCreateDialog == true) {
                    EditorCreateFileDialog(
                        onDismissRequest = { editorVm.setCreateDialogVisible(false) },
                        onConfirm = { name ->
                            editorVm.createFile(name, successState.selectedType)
                            editorVm.setCreateDialogVisible(false)
                        },
                    )
                }
                successState?.deleteTarget?.let { target ->
                    EditorDeleteFileDialog(
                        fileName = target.file.name,
                        onDismissRequest = { editorVm.setDeleteTarget(null) },
                        onDelete = {
                            editorVm.deleteFile(target)
                            editorVm.setDeleteTarget(null)
                        },
                    )
                }
            }

            PlayerSettingsSection.TORRENTS -> {
                PreferenceScreen(
                    items = playerSettingsTorrentItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerSettingsSection.ADVANCED -> {
                PreferenceScreen(
                    items = playerSettingsAdvancedItems(appState, settings),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
