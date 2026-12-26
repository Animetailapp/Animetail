package eu.kanade.presentation.entries.anime.components.cast

import androidx.compose.runtime.Composable
import com.animetail.desktop.player.CastPickerAndQueueDialog

@Composable
fun CastSendDialog(
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
) {
    CastPickerAndQueueDialog(
        onDismiss = onDismiss,
        onCopyText = onCopyText,
    )
}
