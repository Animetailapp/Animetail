package eu.kanade.presentation.entries.anime.components

import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun AnimeNotesTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringRes("action_notes", "Notes")) },
        minLines = 5,
        maxLines = 12,
        modifier = modifier.width(460.dp),
    )
}
