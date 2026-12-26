package eu.kanade.presentation.updates.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import mihon.app.di.appGraph
import mihon.domain.calendar.updatesColumnsFor
import tachiyomi.domain.updates.model.UpdatesLayout
import tachiyomi.presentation.core.util.collectAsState

/** Tiles per row of the updates grid for the current orientation and width. */
@Composable
fun rememberUpdatesColumns(): Int {
    val preferences = LocalContext.current.appGraph.updatesPreferences
    val configuration = LocalConfiguration.current
    val portraitColumns by preferences.gridPortraitColumns.collectAsState()
    val landscapeColumns by preferences.gridLandscapeColumns.collectAsState()
    return updatesColumnsFor(
        landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitColumns = portraitColumns,
        landscapeColumns = landscapeColumns,
        screenWidthDp = configuration.screenWidthDp,
    )
}

private const val HERO_BESIDE_MIN_WIDTH_DP = 600
private const val COMPACT_TWO_COLUMNS_MIN_WIDTH_DP = 700

/** Whether the screen is wide enough that the hero sits next to the wide cards instead of above them. */
@Composable
@ReadOnlyComposable
fun heroBesideWideCards(): Boolean = LocalConfiguration.current.screenWidthDp >= HERO_BESIDE_MIN_WIDTH_DP

/** Compact rows per line: two when the screen is wide enough for their titles. */
@Composable
@ReadOnlyComposable
internal fun compactUpdatesColumns(): Int =
    if (LocalConfiguration.current.screenWidthDp >= COMPACT_TWO_COLUMNS_MIN_WIDTH_DP) 2 else 1

/** How the user wants the updates listed. */
@Composable
fun rememberUpdatesLayout(): UpdatesLayout {
    val layout by LocalContext.current.appGraph.updatesPreferences.layout.collectAsState()
    return layout
}
