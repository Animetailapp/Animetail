package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitlesEmpty(noDownloads: Boolean, onOpenQueue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Outlined.Download,
            contentDescription = null,
            Modifier.size(32.dp),
            MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(if (noDownloads) TLMR.strings.downloads_library_empty else MR.strings.no_results_found),
            style = MaterialTheme.typography.titleMedium,
        )
        if (noDownloads) {
            TextButton(onClick = onOpenQueue) { Text(stringResource(MR.strings.label_download_queue)) }
        }
    }
}
