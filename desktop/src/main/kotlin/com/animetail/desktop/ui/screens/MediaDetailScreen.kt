package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.MediaDetailScreen as AndroidParityMediaDetailScreen

@Composable
fun MediaDetailScreen(appState: DesktopAppState, initialEntry: MediaEntry) {
    AndroidParityMediaDetailScreen(appState = appState, initialEntry = initialEntry)
}
