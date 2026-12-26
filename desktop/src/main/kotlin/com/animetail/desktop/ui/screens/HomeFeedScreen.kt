package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState

/**
 * Thin entrypoint delegating to [eu.kanade.presentation.home.HomeFeedScreen].
 */
@Composable
fun HomeFeedScreen(appState: DesktopAppState) {
    eu.kanade.presentation.home.HomeFeedScreen(appState)
}
