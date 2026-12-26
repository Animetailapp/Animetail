package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadDetailTag
import eu.kanade.presentation.download.library.components.downloadDetailContent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadedTitleSynopsis(
    description: String?,
    genres: List<String>,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var truncated by remember(description) { mutableStateOf(false) }
    val cleanDescription = description?.takeIf(String::isNotBlank)
    val tagLimit = 6
    val canToggle = truncated || genres.size > tagLimit || expanded
    val toggleLabel = if (expanded) {
        stringRes("manga_info_collapse", "Less")
    } else {
        stringRes("manga_info_expand", "More")
    }
    val toggleModifier = if (canToggle) {
        Modifier.clickable(role = Role.Button, onClickLabel = toggleLabel) { expanded = !expanded }
    } else {
        Modifier
    }

    Box(modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .downloadDetailContent()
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
                val heading = if (cleanDescription != null) {
                    stringRes("downloads_synopsis", "Synopsis")
                } else {
                    stringRes("downloads_genres", "Genres")
                }
                Text(
                    text = heading,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (canToggle) {
                    val accent = MaterialTheme.colorScheme.primary
                    Text(toggleLabel, color = accent, style = MaterialTheme.typography.labelLarge)
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = accent,
                    )
                }
            }
            if (cleanDescription != null) {
                Text(
                    text = cleanDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) truncated = it.hasVisualOverflow },
                )
            }
            if (genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val shownGenres = if (expanded) genres else genres.take(tagLimit)
                    shownGenres.forEach { genre -> DownloadDetailTag(genre) }
                }
            }
        }
    }
}
