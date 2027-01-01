package eu.kanade.presentation.entries.anime.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

private const val MAX_NOTES_LENGTH = 250
private const val MAX_NOTES_WARN = MAX_NOTES_LENGTH * 0.9

@Composable
fun AnimeNotesTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fieldValue by remember(value) {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }

    fun applyWrap(prefix: String, suffix: String) {
        val t = fieldValue.text
        val start = fieldValue.selection.min.coerceIn(0, t.length)
        val end = fieldValue.selection.max.coerceIn(0, t.length)
        val selected = t.substring(start, end)
        val replacement = "$prefix$selected$suffix"
        val updated = (t.substring(0, start) + replacement + t.substring(end)).take(MAX_NOTES_LENGTH)
        val cursor = (start + prefix.length + selected.length).coerceIn(0, updated.length)
        fieldValue = TextFieldValue(text = updated, selection = TextRange(cursor))
        onValueChange(updated)
    }

    fun applyLinePrefix(prefix: String) {
        val t = fieldValue.text
        val start = fieldValue.selection.min.coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val updated = (t.substring(0, lineStart) + prefix + t.substring(lineStart)).take(MAX_NOTES_LENGTH)
        val cursor = (start + prefix.length).coerceIn(0, updated.length)
        fieldValue = TextFieldValue(text = updated, selection = TextRange(cursor))
        onValueChange(updated)
    }

    val textLength = fieldValue.text.length

    Column(modifier = modifier.width(500.dp)) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = { next ->
                val clamped = if (next.text.length > MAX_NOTES_LENGTH) {
                    next.copy(text = next.text.take(MAX_NOTES_LENGTH))
                } else {
                    next
                }
                fieldValue = clamped
                onValueChange(clamped.text)
            },
            placeholder = {
                Text(stringRes("notes_placeholder", "Write notes about this entry…"))
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            minLines = 6,
            maxLines = 12,
            modifier = Modifier.fillMaxWidth(),
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(top = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                NotesFormatButton(
                    icon = Icons.Outlined.FormatBold,
                    contentDescription = "Bold",
                    onClick = { applyWrap("**", "**") },
                )
                NotesFormatButton(
                    icon = Icons.Outlined.FormatItalic,
                    contentDescription = "Italic",
                    onClick = { applyWrap("*", "*") },
                )
                NotesFormatButton(
                    icon = Icons.Outlined.FormatUnderlined,
                    contentDescription = "Underline",
                    onClick = { applyWrap("<u>", "</u>") },
                )
                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(22.dp),
                )
                NotesFormatButton(
                    icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                    contentDescription = "Bullet list",
                    onClick = { applyLinePrefix("- ") },
                )
                NotesFormatButton(
                    icon = Icons.Outlined.FormatListNumbered,
                    contentDescription = "Numbered list",
                    onClick = { applyLinePrefix("1. ") },
                )
            }
            Text(
                text = (MAX_NOTES_LENGTH - textLength).toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (textLength > MAX_NOTES_WARN) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

@Composable
private fun NotesFormatButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
