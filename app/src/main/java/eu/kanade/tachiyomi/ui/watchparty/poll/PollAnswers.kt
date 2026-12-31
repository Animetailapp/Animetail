package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.ui.watchparty.components.FoundCover
import eu.kanade.tachiyomi.ui.watchparty.components.text
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PollQuestion(draft: PollDraft) {
    PollField(
        value = draft.question,
        placeholder = stringResource(TLMR.strings.watch_party_poll_write_question),
        onChange = { draft.question = it },
        textStyle = MaterialTheme.typography.titleMedium,
    )
}

@Composable
internal fun PollAnswers(draft: PollDraft, onPickAnime: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        Text(
            text = stringResource(TLMR.strings.watch_party_poll_answers),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        draft.options.forEachIndexed { index, option ->
            if (option.anime != null) {
                AnimeOption(option.text, option.anime, onRemove = { draft.remove(index) })
                return@forEachIndexed
            }
            PollField(
                value = option.text,
                placeholder = stringResource(TLMR.strings.watch_party_poll_option, index + 1),
                onChange = { draft.write(index, it) },
                leadingIcon = { AnswerNumber(index + 1) },
                trailingIcon = {
                    if (draft.options.size > 2 || option.text.isNotEmpty()) {
                        IconButton(onClick = { draft.remove(index) }) {
                            Icon(Icons.Outlined.Close, stringResource(MR.strings.action_remove))
                        }
                    }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            AddButton(
                icon = Icons.Outlined.Movie,
                text = stringResource(TLMR.strings.watch_party_poll_add_anime),
                onClick = onPickAnime,
            )
            AddButton(
                icon = Icons.Outlined.Add,
                text = stringResource(TLMR.strings.watch_party_poll_add_option),
                onClick = draft::add,
                isEnabled = draft.canAdd,
            )
        }
    }
}

@Composable
private fun RowScope.AddButton(icon: ImageVector, text: String, onClick: () -> Unit, isEnabled: Boolean = true) {
    FilledTonalButton(
        onClick = onClick,
        enabled = isEnabled,
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.mediumSmall),
        modifier = Modifier.weight(1f),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
        )
    }
}

@Composable
private fun AnswerNumber(number: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(28.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Text("$number", style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun PollField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, style = textStyle) },
        textStyle = textStyle,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = MaterialTheme.shapes.large,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AnimeOption(title: String, anime: PlannedAnime, onRemove: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            FoundCover(anime)
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Close, stringResource(MR.strings.action_remove))
            }
        }
    }
}
