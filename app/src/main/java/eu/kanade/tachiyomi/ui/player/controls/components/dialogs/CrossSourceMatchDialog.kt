package eu.kanade.tachiyomi.ui.player.controls.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.ui.player.Dialogs
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.TextButton
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Asks which search result on a fallback source is the anime being played, when the title search
 * isn't sure. The answer is remembered for the anime and source.
 */
@Composable
fun CrossSourceMatchDialog(dialog: Dialogs.CrossSourceMatch) {
    PlayerDialog(
        title = stringResource(TLMR.strings.cross_source_match_title, dialog.sourceName),
        modifier = Modifier.fillMaxWidth(fraction = 0.6f),
        onDismissRequest = dialog.onDismissRequest,
    ) {
        Text(
            text = stringResource(TLMR.strings.cross_source_match_message, dialog.animeTitle),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
            itemsIndexed(dialog.candidates) { index, candidate ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dialog.onPick(index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = candidate.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 36.dp, height = 52.dp)
                            .clip(MaterialTheme.shapes.small),
                    )
                    Text(
                        text = candidate.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = dialog.onNotOnSource) {
                Text(stringResource(TLMR.strings.cross_source_match_none))
            }
            TextButton(onClick = dialog.onDismissRequest) {
                Text(stringResource(TLMR.strings.cross_source_match_skip))
            }
        }
    }
}
