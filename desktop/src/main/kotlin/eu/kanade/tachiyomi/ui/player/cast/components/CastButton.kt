package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus

@Composable
fun CastButton(
    status: CastPlaybackStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
) {
    val connected = status != CastPlaybackStatus.DISCONNECTED
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = if (connected) Icons.Default.CastConnected else Icons.Default.Cast,
            contentDescription = stringRes("action_cast", "Cast"),
            tint = if (connected) MaterialTheme.colorScheme.primary else tint,
        )
    }
}
