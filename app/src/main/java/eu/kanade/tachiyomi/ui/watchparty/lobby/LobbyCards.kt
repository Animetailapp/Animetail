package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun RoomsHeader(title: StringResource, isSearching: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        if (isSearching) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
    }
}

@Composable
internal fun HowItWorks(modifier: Modifier = Modifier) {
    val steps = listOf(
        TLMR.strings.watch_party_how_invite,
        TLMR.strings.watch_party_how_play,
        TLMR.strings.watch_party_how_sync,
    )
    CollapsibleSection(
        title = stringResource(TLMR.strings.watch_party_how),
        summary = stringResource(TLMR.strings.watch_party_how_summary),
        icon = Icons.Outlined.Info,
        modifier = modifier,
    ) {
        steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                val color = MaterialTheme.colorScheme.onSurfaceVariant
                Text("${index + 1}.", style = MaterialTheme.typography.bodyMedium, color = color)
                Text(stringResource(step), style = MaterialTheme.typography.bodyMedium, color = color)
            }
        }
    }
}
