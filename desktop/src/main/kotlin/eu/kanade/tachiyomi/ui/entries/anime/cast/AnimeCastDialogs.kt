package eu.kanade.tachiyomi.ui.entries.anime.cast

import androidx.compose.runtime.Composable
import com.animetail.desktop.player.CastPickerAndQueueDialog

@Composable
fun AnimeCastDialogs(
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
) {
    CastPickerAndQueueDialog(
        onDismiss = onDismiss,
        onCopyText = onCopyText,
    )
}
