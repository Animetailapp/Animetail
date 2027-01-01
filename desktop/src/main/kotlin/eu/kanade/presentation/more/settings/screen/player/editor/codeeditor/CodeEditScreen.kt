package eu.kanade.presentation.more.settings.screen.player.editor.codeeditor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditScreen(
    screenModel: CodeEditScreenModel,
    navigateUp: () -> Unit,
) {
    val state by screenModel.state.collectAsState()

    Scaffold(
        topBar = {
            AppBar(
                title = state.fileName + if (state.isModified) " *" else "",
                navigateUp = navigateUp,
                actions = {
                    IconButton(
                        enabled = !state.isSaving,
                        onClick = { screenModel.save() },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = stringRes("action_save", "Save"),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        val highlight = remember(state.fileName) {
            if (state.fileName.endsWith(".lua", ignoreCase = true)) {
                luaHighlight(githubTheme)
            } else {
                confHighlight(githubTheme)
            }
        }
        val syntaxVisualTransformation = remember(highlight) {
            VisualTransformation { text ->
                TransformedText(highlight.toAnnotatedString(text.text), OffsetMapping.Identity)
            }
        }
        OutlinedTextField(
            value = state.content,
            onValueChange = screenModel::updateContent,
            visualTransformation = syntaxVisualTransformation,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(12.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            isError = state.errorMessage != null,
            supportingText = state.errorMessage?.let { msg -> { Text(msg) } },
        )
    }
}
