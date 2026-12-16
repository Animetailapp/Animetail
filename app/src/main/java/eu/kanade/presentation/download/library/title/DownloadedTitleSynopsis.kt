package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadDetailTag
import eu.kanade.presentation.download.library.components.downloadDetailContent
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitleSynopsis(details: DownloadedTitleDetails) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var truncated by remember(details.description) { mutableStateOf(false) }
    val description = details.description?.takeIf(String::isNotBlank)
    val tagLimit = 6
    val canToggle = truncated || details.genres.size > tagLimit || expanded
    val toggleLabel = stringResource(if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand)
    val toggleModifier = if (canToggle) {
        Modifier.clickable(role = Role.Button, onClickLabel = toggleLabel) { expanded = !expanded }
    } else {
        Modifier
    }
    Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.downloadDetailContent()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .then(toggleModifier)
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val heading = if (description != null) {
                    TLMR.strings.downloads_synopsis
                } else {
                    TLMR.strings.downloads_genres
                }
                Text(
                    stringResource(heading),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (canToggle) {
                    val accent = MaterialTheme.colorScheme.primary
                    Text(toggleLabel, color = accent, style = MaterialTheme.typography.labelLarge)
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = accent)
                }
            }
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) truncated = it.hasVisualOverflow },
                )
            }
            if (details.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val genres = if (expanded) details.genres else details.genres.take(tagLimit)
                    genres.forEach { genre -> DownloadDetailTag(genre) }
                }
            }
        }
    }
}
