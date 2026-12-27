package eu.kanade.presentation.updates.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mihon.app.di.appGraph
import tachiyomi.domain.updates.model.CompactRowSize
import tachiyomi.domain.updates.model.CompactRowStyle
import tachiyomi.domain.updates.model.ReleaseScreen
import tachiyomi.domain.updates.model.UpdatesLayout
import tachiyomi.domain.updates.service.ReleaseListPreferences
import tachiyomi.presentation.core.util.collectAsState

private val OuterCorner = 16.dp

/** Measures and look of the rows of a compact list, as chosen by the user. */
data class CompactRowDesign(
    val size: CompactRowSize,
    val style: CompactRowStyle,
    val blurredBackground: Boolean,
    val showCover: Boolean,
    val showGenres: Boolean,
) {
    val coverWidth: Dp = when (size) {
        CompactRowSize.SMALL -> 34.dp
        CompactRowSize.MEDIUM -> 48.dp
        CompactRowSize.LARGE -> 64.dp
    }
    val coverHeight: Dp = when (size) {
        CompactRowSize.SMALL -> 48.dp
        CompactRowSize.MEDIUM -> 68.dp
        CompactRowSize.LARGE -> 90.dp
    }
    val coverShape: Shape = RoundedCornerShape(if (size == CompactRowSize.SMALL) 6.dp else 8.dp)

    val startPadding: Dp = when {
        !showCover -> 16.dp
        size == CompactRowSize.SMALL -> 8.dp
        else -> 12.dp
    }
    val verticalPadding: Dp = when (size) {
        CompactRowSize.SMALL -> 4.dp
        CompactRowSize.MEDIUM -> 8.dp
        CompactRowSize.LARGE -> 10.dp
    }

    /** Between the cover, the texts and what follows them. */
    val contentSpacing: Dp = if (size == CompactRowSize.SMALL) 10.dp else 16.dp
    val textSpacing: Dp = if (size == CompactRowSize.SMALL) 1.dp else 3.dp

    /** Where the texts start, to line up rows without a cover with them. */
    val textStart: Dp = if (showCover) startPadding + coverWidth + contentSpacing else startPadding

    /** Small rows have room for a single line under the title. */
    val singleDetailLine: Boolean = size == CompactRowSize.SMALL

    /** Rows of the same day almost touch when joined, so they read as one block. */
    val rowSpacing: Dp = when (style) {
        CompactRowStyle.JOINED -> 2.dp
        CompactRowStyle.SEPARATED -> 8.dp
        CompactRowStyle.DIVIDED -> 0.dp
    }

    val titleMaxLines: Int = if (size == CompactRowSize.LARGE) 2 else 1

    val titleStyle: TextStyle
        @Composable
        @ReadOnlyComposable
        get() = with(MaterialTheme.typography) { if (size == CompactRowSize.LARGE) titleMedium else titleSmall }

    /** Color of the texts under the title, which need more contrast over a cover. */
    val detailColor: Color
        @Composable
        @ReadOnlyComposable
        get() = with(MaterialTheme.colorScheme) {
            if (blurredBackground) onSurface.copy(alpha = 0.8f) else onSurfaceVariant
        }

    private val innerCorner: Dp = when (style) {
        CompactRowStyle.JOINED -> 4.dp
        CompactRowStyle.SEPARATED -> OuterCorner
        CompactRowStyle.DIVIDED -> 0.dp
    }

    fun rowShape(position: DayPosition): Shape {
        val top = if (position.isFirst) OuterCorner else innerCorner
        val bottom = if (position.isLast) OuterCorner else innerCorner
        return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    }

    /** Whether a line separates the row from the next one. */
    fun hasDivider(position: DayPosition): Boolean = style == CompactRowStyle.DIVIDED && !position.isLast
}

/** The preferences that hold the design of [screen], which may be the ones of the updates. */
@Composable
internal fun rememberReleaseList(screen: ReleaseScreen): ReleaseListPreferences {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.updatesPreferences }
    val upcomingFollowsUpdates by preferences.upcomingFollowsUpdates.collectAsState()
    return preferences.releaseList(screen, upcomingFollowsUpdates)
}

/** The design of the compact rows of [screen], or null while it shows cards. */
@Composable
fun rememberCompactRowDesign(screen: ReleaseScreen): CompactRowDesign? {
    val list = rememberReleaseList(screen)
    val layout by list.layout.collectAsState()
    return if (layout == UpdatesLayout.COMPACT) list.rememberRowDesign() else null
}

/** Whether [screen] shows the genres of its releases, as cards or as compact rows. */
@Composable
fun rememberShowGenres(screen: ReleaseScreen): Boolean {
    val showGenres by rememberReleaseList(screen).showGenres.collectAsState()
    return showGenres
}

@Composable
internal fun ReleaseListPreferences.rememberRowDesign(): CompactRowDesign {
    val size by rowSize.collectAsState()
    val style by rowStyle.collectAsState()
    val blurred by blurredBackground.collectAsState()
    val covers by showCovers.collectAsState()
    val genres by showGenres.collectAsState()
    return remember(size, style, blurred, covers, genres) {
        CompactRowDesign(size, style, blurred, covers, genres)
    }
}
