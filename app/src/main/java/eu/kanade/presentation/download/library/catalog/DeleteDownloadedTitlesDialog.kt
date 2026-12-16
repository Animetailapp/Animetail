package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import eu.kanade.presentation.download.library.components.DeleteDownloadSelectionDialog
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DeleteDownloadedTitlesDialog(
    targets: List<DownloadedTitle>,
    deletingAll: Boolean,
    anime: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    DeleteDownloadSelectionDialog(
        title = stringResource(
            if (deletingAll) TLMR.strings.downloads_delete_all else TLMR.strings.downloads_delete_selected,
        ),
        summary = targets.singleOrNull()?.title ?: stringResource(
            TLMR.strings.downloads_delete_titles_summary,
            targets.size,
            downloadCountText(anime, targets.sumOf { it.count }),
        ),
        onDismiss = onDismiss,
        onDelete = onDelete,
    )
}
