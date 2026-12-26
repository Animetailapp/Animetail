package eu.kanade.presentation.more.settings.screen.player.editor.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

enum class EditorFileType(val extension: String, val label: String) {
    CONF(".conf", "mpv.conf"),
    INPUT(".conf", "input.conf"),
    LUA(".lua", "Script (.lua)"),
    GLSL(".glsl", "Shader (.glsl)"),
}

@Composable
fun EditorTypeDropdown(
    selectedType: EditorFileType,
    onTypeSelected: (EditorFileType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(text = selectedType.label)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            EditorFileType.entries.forEach { fileType ->
                DropdownMenuItem(
                    text = { Text(text = fileType.label) },
                    onClick = {
                        expanded = false
                        onTypeSelected(fileType)
                    },
                )
            }
        }
    }
}
