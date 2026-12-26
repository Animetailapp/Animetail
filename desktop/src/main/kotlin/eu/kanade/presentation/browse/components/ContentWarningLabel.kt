package eu.kanade.presentation.browse.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

@Composable
fun ContentWarningLabel(
    isNsfw: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isNsfw) return
    ExtensionPill(
        text = stringRes("ext_content_warning_nsfw", "18+"),
        color = MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}
