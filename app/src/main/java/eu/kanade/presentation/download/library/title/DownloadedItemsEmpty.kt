package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.downloadDetailContent
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedItemsEmpty(noItems: Boolean, filtered: Boolean, onShowAll: () -> Unit) {
    val message = if (noItems) TLMR.strings.downloads_no_playable_items else MR.strings.no_results_found
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.downloadDetailContent(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(message), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (filtered) {
                    TextButton(onClick = onShowAll) {
                        Text(stringResource(TLMR.strings.downloads_show_all_items))
                    }
                }
            }
        }
    }
}
