package eu.kanade.presentation.history

import androidx.compose.runtime.compositionLocalOf

/**
 * Lets a row tell the screen it is being swiped, so the tab pager above stops taking the gesture once the finger
 * reaches the edge. Defaults to a no-op outside the history tabs.
 */
val LocalHistoryRowSwipe = compositionLocalOf<(swiping: Boolean) -> Unit> { {} }
