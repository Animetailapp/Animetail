package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CloseLostCastButton
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** What the mini player offers after its device went away: connect to it again or give the queue up. */
@Composable
internal fun LostCastMiniActions(connecting: Boolean, onReconnect: () -> Unit, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (connecting) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        } else {
            IconButton(onClick = onReconnect) {
                Icon(
                    imageVector = Icons.Default.Cast,
                    contentDescription = stringResource(TLMR.strings.cast_reconnect),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        CloseLostCastButton(onClose = onClose)
    }
}
