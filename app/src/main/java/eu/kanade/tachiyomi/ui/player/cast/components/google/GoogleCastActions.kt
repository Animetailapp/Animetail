package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Quick actions for the connected device. Sending and picking a quality need the player's video, so
 * they are left out elsewhere.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleCastActions(
    onOpenControls: () -> Unit,
    onSendVideo: (() -> Unit)?,
    onChooseQuality: (() -> Unit)?,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        ActionChip(Icons.Default.OpenInFull, TLMR.strings.cast_open_controls, onOpenControls)
        onSendVideo?.let { ActionChip(Icons.AutoMirrored.Filled.Send, TLMR.strings.cast_send_current_video, it) }
        onChooseQuality?.let { ActionChip(Icons.Default.HighQuality, TLMR.strings.cast_quality, it) }
        ActionChip(Icons.Default.LinkOff, TLMR.strings.cast_disconnect, onDisconnect, destructive = true)
    }
}

@Composable
private fun ActionChip(icon: ImageVector, label: StringResource, onClick: () -> Unit, destructive: Boolean = false) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint) },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = if (destructive) tint else MaterialTheme.colorScheme.onSurface,
        ),
    )
}
