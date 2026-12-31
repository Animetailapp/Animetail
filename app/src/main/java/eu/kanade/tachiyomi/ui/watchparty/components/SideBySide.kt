package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.material.padding

/**
 * A sheet of two parts, one over the other or side by side: over a video the screen lies on its side, where a column
 * wouldn't fit without scrolling.
 *
 * @param title over both, null when the first one already says what it's about.
 * @param firstShare how much of the width is for the first one.
 * @param footer stays in sight below both while they are scrolled.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TwoPartSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    firstShare: Float = .4f,
    footer: (@Composable () -> Unit)? = null,
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
) {
    val spacing = Arrangement.spacedBy(MaterialTheme.padding.medium)
    val isWide = isWideSheet()
    PartySheetFrame(onDismissRequest, maxWidth = if (isWide) WIDE_WIDTH.dp else 460.dp) {
        // Lying on its side, the keyboard only leaves room for what is being written.
        val isCramped = isWide && WindowInsets.isImeVisible
        Column(Modifier.padding(horizontal = MaterialTheme.padding.large)) {
            if (isWide) {
                if (title != null && !isCramped) {
                    SheetHeader(
                        title,
                        onDismissRequest,
                        modifier = Modifier.padding(top = MaterialTheme.padding.medium),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    // Below a title both start at the same height.
                    verticalAlignment = if (title == null) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                ) {
                    SheetPart(Modifier.weight(firstShare), first)
                    SheetPart(Modifier.weight(1f - firstShare), second)
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = MaterialTheme.padding.large),
                    verticalArrangement = spacing,
                ) {
                    if (title != null) SheetHeader(title, onDismissRequest)
                    first()
                    second()
                }
            }
            if (footer != null && !isCramped) {
                Box(Modifier.padding(bottom = MaterialTheme.padding.medium)) { footer() }
            }
        }
    }
}

/** Moves on its own, or the shortest of both would leave an empty side. */
@Composable
private fun SheetPart(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        content = content,
    )
}

/** Whether the parts of a [TwoPartSheet] go side by side. */
@Composable
internal fun isWideSheet(): Boolean {
    val screen = LocalConfiguration.current
    return screen.screenHeightDp < SHORT_HEIGHT && screen.screenWidthDp >= WIDE_WIDTH
}

private const val SHORT_HEIGHT = 520
private const val WIDE_WIDTH = 640
