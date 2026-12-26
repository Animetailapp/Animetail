package eu.kanade.tachiyomi.ui.download.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload

/**
 * 1:1 desktop port of Android's `AnimeDownloadQueueScreen`.
 */
@Composable
fun AnimeDownloadQueueScreen(
    viewModel: AnimeDownloadQueueViewModel,
    modifier: Modifier = Modifier,
) {
    val queue by viewModel.queue.collectAsState()
    if (queue.isEmpty()) {
        Text(
            text = stringRes("information_no_downloads", "No downloads"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(24.dp),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(queue, key = { it.episodeId }) { item ->
            AnimeQueueRow(item)
        }
    }
}

@Composable
private fun AnimeQueueRow(download: AnimeDownload) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(download.animeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(download.episodeName, style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(
                progress = { (download.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
