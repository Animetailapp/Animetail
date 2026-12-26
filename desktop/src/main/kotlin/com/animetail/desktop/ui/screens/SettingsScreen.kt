package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState

@Composable
fun SettingsScreen(appState: DesktopAppState, initialCategory: String? = null) =
    eu.kanade.presentation.more.settings.screen.SettingsScreen(appState, initialCategory)
