package eu.kanade.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/** Title, scope and actions of the editor; the [tabs] sit beside the title in landscape and below it otherwise. */
@Composable
internal fun PriorityHeader(
    scopeLabel: String?,
    landscape: Boolean,
    tabs: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(AYMR.strings.pref_hosters_priority),
                style = if (landscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (scopeLabel != null && !landscape) {
                Text(
                    text = scopeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Row(
            modifier = Modifier.padding(
                start = 24.dp,
                end = 12.dp,
                top = if (landscape) 4.dp else 12.dp,
                bottom = if (landscape) 4.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            title(Modifier.weight(1f))
            if (landscape && tabs != null) {
                Row(Modifier.width(320.dp).padding(horizontal = 8.dp)) { tabs() }
            }
            actions()
        }
        if (!landscape && tabs != null) {
            Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) { tabs() }
        }
    }
}
