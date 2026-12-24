package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun CategoryTag(category: HosterCategory) {
    val colors = MaterialTheme.colorScheme
    val download = category == HosterCategory.Download
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (download) colors.tertiaryContainer else colors.secondaryContainer,
        contentColor = if (download) colors.onTertiaryContainer else colors.onSecondaryContainer,
    ) {
        Box(Modifier.height(20.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(text = stringResource(category.label), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
