package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityDetailHeader(name: String, category: HosterCategory?, sources: List<String>) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (category != null || sources.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (category != null) {
                    val download = category == HosterCategory.Download
                    DetailChip(
                        icon = category.icon,
                        text = stringResource(category.label),
                        container = if (download) colors.tertiaryContainer else colors.secondaryContainer,
                        content = if (download) colors.onTertiaryContainer else colors.onSecondaryContainer,
                    )
                }
                sources.forEach { source ->
                    DetailChip(
                        icon = Icons.Outlined.Extension,
                        text = source,
                        container = colors.surfaceContainerHighest,
                        content = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val HosterCategory.icon: ImageVector
    get() = when (this) {
        HosterCategory.Subtitled -> Icons.Outlined.ClosedCaption
        HosterCategory.Dubbed -> Icons.Outlined.RecordVoiceOver
        HosterCategory.Latin, HosterCategory.Castilian -> Icons.Outlined.Translate
        HosterCategory.Download -> Icons.Outlined.Download
    }

// Fixed height so chips with and without icons, or with different fonts, line up on one baseline.
@Composable
private fun DetailChip(icon: ImageVector, text: String, container: Color, content: Color) {
    Surface(
        modifier = Modifier.height(32.dp),
        shape = RoundedCornerShape(10.dp),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
