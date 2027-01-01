package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

/**
 * 1:1 desktop port of Android's `ScreenshotSheet` action controls.
 */
@Composable
fun ScreenshotSheetActions(
    includeSubtitles: Boolean,
    enabled: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringRes("desktop_include_subtitles", "Include subtitles"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(checked = includeSubtitles, onCheckedChange = onToggleSubtitles)
        }
        Button(onClick = onSave, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringRes("desktop_save_image", "Save image"))
        }
        OutlinedButton(onClick = onSaveAs, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("${stringRes("action_save", "Save")}…")
        }
        OutlinedButton(onClick = onCopy, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringRes("desktop_copy_image", "Copy image"))
        }
    }
}
