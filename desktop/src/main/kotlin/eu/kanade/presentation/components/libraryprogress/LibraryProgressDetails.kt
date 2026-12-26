package eu.kanade.presentation.components.libraryprogress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.data.library.LibraryJobState
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Expanded details for the active library job. Wide screens lay multiple sections side by side.
 */
@Composable
internal fun LibraryProgressDetails(
    state: LibraryJobState,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (!state.isRunning) return
    val errorColor = MaterialTheme.colorScheme.error
    val label = when (state.mediaType) {
        MediaType.ANIME -> stringResource(MR.strings.label_anime)
        MediaType.MANGA -> stringResource(MR.strings.label_manga)
        null -> null
    }
    val tiles = buildList {
        add(
            StatTile(
                value = "${state.current}/${state.total}",
                label = stringResource(TLMR.strings.progress_banner_tile_checked),
                color = contentColor,
            ),
        )
        if (state.errorsCount > 0) {
            add(
                StatTile(
                    value = state.errorsCount.toString(),
                    label = stringResource(TLMR.strings.progress_banner_tile_failed),
                    color = errorColor,
                ),
            )
        }
    }
    val workingOn = state.currentTitle.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    JobSection(
                        contentColor = contentColor,
                        title = label,
                        fraction = state.fractionOf(LibraryJobKind.UPDATE),
                        tiles = tiles,
                        workingOnLabel = stringResource(TLMR.strings.progress_banner_checking_label),
                        workingOn = workingOn,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                JobSection(
                    contentColor = contentColor,
                    title = label,
                    fraction = state.fractionOf(LibraryJobKind.UPDATE),
                    tiles = tiles,
                    workingOnLabel = stringResource(TLMR.strings.progress_banner_checking_label),
                    workingOn = workingOn,
                )
            }
        }
    }
}

private val SIDE_BY_SIDE_MIN_WIDTH = 600.dp
