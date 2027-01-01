package eu.kanade.presentation.more.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.i18n.rememberSupportedAppLanguages
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.AnimetailLogoVector
import com.animetail.desktop.ui.components.pickDirectoryAsync
import com.animetail.desktop.ui.theme.resolveColorScheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.RocketLaunch
import tachiyomi.presentation.core.components.material.padding

@Composable
internal fun OnboardingScreen(
    steps: List<OnboardingStep>,
    onComplete: () -> Unit,
    onRestoreBackup: (() -> Unit)? = null,
) {
    var currentStepIndex by remember(steps) { mutableIntStateOf(0) }
    val safeIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)
    val isLastStep = safeIndex >= steps.lastIndex

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MaterialTheme.padding.medium),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                if (steps.size > 1) {
                    LinearProgressIndicator(
                        progress = { (safeIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Button(
                    enabled = currentStep?.isComplete ?: true,
                    onClick = {
                        if (isLastStep) {
                            onComplete()
                        } else {
                            currentStepIndex = safeIndex + 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isLastStep) {
                            stringRes("onboarding_action_finish", "Get started")
                        } else {
                            stringRes("onboarding_action_next", "Next")
                        },
                    )
                }
                if (safeIndex == 0 && onRestoreBackup != null) {
                    TextButton(
                        onClick = onRestoreBackup,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringRes("pref_restore_backup", "Restore backup"))
                    }
                }
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            if (currentStep != null) {
                AnimatedContent(
                    targetState = currentStep,
                    label = "onboarding_step",
                ) { step ->
                    step.Content()
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    appState: DesktopAppState,
    onFinish: () -> Unit,
) {
    val settings by appState.settingsStore.settings.collectAsState()
    var step by remember { mutableIntStateOf(0) }

    val stepTitles = listOf(
        stringRes("onboarding_heading", "Welcome!"),
        "${stringRes("pref_app_language", "Language")} & ${stringRes("pref_category_theme", "Theme")}",
        stringRes("label_data_storage", "Storage"),
        stringRes("onboarding_action_finish", "Ready"),
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth().heightIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 4.dp,
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OnboardingStepHeader(
                        stepTitles = stepTitles,
                        currentStep = step,
                        onSelectStep = { step = it },
                    )
                    HorizontalDivider()

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 24.dp),
                    ) {
                        when (step) {
                            0 -> OnboardingWelcomeStep()

                            1 -> OnboardingLanguageThemeStep(
                                appState = appState,
                                settings = settings,
                            )

                            2 -> OnboardingStorageStep(
                                appState = appState,
                                settings = settings,
                            )

                            else -> OnboardingReadyStep(
                                appState = appState,
                                settings = settings,
                            )
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (step > 0) {
                            OutlinedButton(onClick = { step-- }) {
                                Text(stringRes("action_webview_back", "Back"))
                            }
                        } else {
                            TextButton(onClick = onFinish) {
                                Text(stringRes("desktop_skip", "Skip"))
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (step < stepTitles.lastIndex) {
                                Button(onClick = { step++ }) {
                                    Text(stringRes("onboarding_action_next", "Next"))
                                }
                            } else {
                                Button(onClick = onFinish) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringRes("onboarding_action_finish", "Get started"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepHeader(
    stepTitles: List<String>,
    currentStep: Int,
    onSelectStep: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        stepTitles.forEachIndexed { idx, title ->
            val isCompleted = idx < currentStep
            val isCurrent = idx == currentStep
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectStep(idx) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isCompleted -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep() {
    val appTitle = stringRes("desktop_app_title", "Animetail Desktop")
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AnimetailLogoVector,
            contentDescription = appTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(84.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringRes("onboarding_heading", "Welcome!"),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringRes(
                "onboarding_description",
                "Let's set some things up first. You can always change these in the settings later too.",
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 520.dp),
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OnboardingHighlightCard(
                icon = Icons.Default.Language,
                title = stringRes("pref_app_language", "Language"),
                subtitle = stringRes("desktop_onboarding_languages_desc", "70+ languages supported"),
                modifier = Modifier.weight(1f),
            )
            OnboardingHighlightCard(
                icon = Icons.Default.Palette,
                title = stringRes("pref_category_theme", "Theme"),
                subtitle = stringRes("desktop_onboarding_themes_desc", "20 color themes & AMOLED"),
                modifier = Modifier.weight(1f),
            )
            OnboardingHighlightCard(
                icon = Icons.Default.FolderOpen,
                title = stringRes("pref_category_downloads", "Downloads"),
                subtitle = stringRes("desktop_onboarding_downloads_desc", "Offline library & backups"),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OnboardingHighlightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OnboardingLanguageThemeStep(
    appState: DesktopAppState,
    settings: AppSettings,
) {
    val systemIsDark = isSystemInDarkTheme()
    val isDark = settings.themeMode.isDark(systemIsDark)
    val languages = rememberSupportedAppLanguages()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringRes("pref_category_theme", "Theme"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val modes = DesktopThemeMode.entries
            modes.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = settings.themeMode == mode,
                    onClick = { appState.settingsStore.update { it.copy(themeMode = mode) } },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                    label = { Text(mode.localizedLabel(), maxLines = 1) },
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(DesktopColorTheme.entries, key = { it.name }) { theme ->
                val selected = settings.colorTheme == theme
                val scheme = remember(theme, isDark, settings.amoledDark, settings.customThemeColorHex) {
                    resolveColorScheme(
                        theme,
                        isDark,
                        isDark && settings.amoledDark,
                        settings.customThemeColorHex,
                    )
                }
                Surface(
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { appState.settingsStore.update { it.copy(colorTheme = theme) } },
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else scheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(scheme.secondary),
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(scheme.tertiary),
                            )
                        }
                        Text(
                            text = theme.localizedLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            text = stringRes("pref_app_language", "App language"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Surface(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            LazyColumn(contentPadding = PaddingValues(6.dp)) {
                items(languages, key = { it.langTag.ifBlank { "default" } }) { option ->
                    val isSelected = settings.appLanguage.equals(option.langTag, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                            )
                            .clickable {
                                appState.settingsStore.update { it.copy(appLanguage = option.langTag) }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (!option.localizedDisplayName.isNullOrBlank()) {
                                Text(
                                    text = option.localizedDisplayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStorageStep(
    appState: DesktopAppState,
    settings: AppSettings,
) {
    val appTitle = stringRes("desktop_app_title", "Animetail Desktop")
    val activeDir = settings.downloadDir.ifBlank { appState.downloadManager.downloadRootDir().absolutePath }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = Icons.Default.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = stringRes("pref_category_downloads", "Downloads & Storage"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringRes(
                "onboarding_storage_info",
                "Select a folder where %1\$s will store chapter downloads, backups, and more.\n\n" +
                    "A dedicated folder is recommended.\n\nSelected folder: %2\$s",
                appTitle,
                activeDir,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = activeDir,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    pickDirectoryAsync(appTitle) { dir ->
                        if (dir != null) {
                            appState.settingsStore.update { it.copy(downloadDir = dir.absolutePath) }
                        }
                    }
                },
            ) {
                Text(stringRes("onboarding_storage_action_select", "Select a folder"))
            }
            if (settings.downloadDir.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        appState.settingsStore.update { it.copy(downloadDir = "") }
                    },
                ) {
                    Text(stringRes("action_reset", "Reset"))
                }
            }
        }
    }
}

@Composable
private fun OnboardingReadyStep(
    appState: DesktopAppState,
    settings: AppSettings,
) {
    val appTitle = stringRes("desktop_app_title", "Animetail Desktop")
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.RocketLaunch,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Column {
                Text(
                    text = stringRes("onboarding_action_finish", "Get started"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringRes(
                        "onboarding_guides_new_user",
                        "New to %s? We recommend checking out the getting started guide.",
                        appTitle,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = stringRes("label_notifications", "Notifications"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringRes(
                                    "onboarding_permission_notifications_description",
                                    "Get notified for library updates and more.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = settings.desktopNotifications,
                        onCheckedChange = { enabled ->
                            appState.settingsStore.update { it.copy(desktopNotifications = enabled) }
                        },
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = stringRes(
                                    "desktop_minimize_to_tray",
                                    "Minimize to system tray",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringRes(
                                    "desktop_minimize_to_tray_summary",
                                    "Keep the app running in the tray when closing the window",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = settings.minimizeToTray,
                        onCheckedChange = { enabled ->
                            appState.settingsStore.update { it.copy(minimizeToTray = enabled) }
                        },
                    )
                }
            }
        }
    }
}
