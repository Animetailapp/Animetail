package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * Shows only what this participant is allowed to do.
 *
 * @param isCompact leaves more room for the messages, for when the keyboard covers most of them.
 * @param draft what is being written, for whoever shows this in one place or another.
 */
@Composable
internal fun ChatInput(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    draft: MutableState<String> = rememberSaveable { mutableStateOf("") },
) {
    val self = state.room.participants.find { it.id == state.selfId }
    if (!state.isHost && (!state.room.settings.participantsCanChat || self?.isMuted == true)) {
        Text(
            text = stringResource(TLMR.strings.watch_party_cannot_chat),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth().padding(MaterialTheme.padding.medium),
        )
        return
    }

    var text by draft
    var showsReactions by rememberSaveable { mutableStateOf(false) }
    val height by animateDpAsState(if (isCompact) COMPACT_HEIGHT else HEIGHT, label = "chatInputHeight")
    fun send() {
        if (text.isBlank()) return
        manager.send(ParticipantMessage.Chat(text))
        text = ""
    }
    Column(
        modifier.padding(
            horizontal = MaterialTheme.padding.small,
            vertical = if (isCompact) MaterialTheme.padding.extraSmall else MaterialTheme.padding.small,
        ),
    ) {
        AnimatedVisibility(showsReactions) { Reactions(onReact = { manager.send(ParticipantMessage.React(it)) }) }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            MessageField(
                text = text,
                onChange = { text = it },
                onSend = ::send,
                onToggleReactions = { showsReactions = !showsReactions },
                height = height,
                modifier = Modifier.weight(1f),
            )
            SendButton(isEnabled = text.isNotBlank(), size = height, onClick = ::send)
        }
    }
}

@Composable
private fun Reactions(onReact: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        HostedRoom.REACTIONS.forEach { emoji ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable { onReact(emoji) }
                    .padding(vertical = MaterialTheme.padding.small),
                contentAlignment = Alignment.Center,
            ) { Text(emoji, style = MaterialTheme.typography.titleLarge) }
        }
    }
}

/** The one of Material can't be lower than 56 dp, too much beside a video in landscape. */
@Composable
private fun MessageField(
    text: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    onToggleReactions: () -> Unit,
    height: Dp,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    val enterSends by remember { context.appGraph.watchPartyPreferences.enterSends() }.collectAsState()
    BasicTextField(
        value = text,
        onValueChange = onChange,
        modifier = modifier,
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = enterSends,
        maxLines = if (enterSends) 1 else MAX_LINES,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (enterSends) ImeAction.Send else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onSend = { onSend() }),
        decorationBox = { field ->
            Surface(color = colors.surfaceContainerHighest, shape = FIELD_SHAPE) {
                Row(Modifier.heightIn(min = height), verticalAlignment = Alignment.Bottom) {
                    RoundButton(
                        icon = Icons.Outlined.AddReaction,
                        description = stringResource(TLMR.strings.watch_party_reactions),
                        size = height,
                        onClick = onToggleReactions,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .align(Alignment.CenterVertically)
                            .padding(end = MaterialTheme.padding.medium, top = 6.dp, bottom = 6.dp),
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = stringResource(TLMR.strings.watch_party_write),
                                style = style,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        field()
                    }
                }
            }
        },
    )
}

@Composable
private fun SendButton(isEnabled: Boolean, size: Dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (isEnabled) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (isEnabled) colors.onPrimary else colors.onSurfaceVariant,
        shape = CircleShape,
    ) {
        RoundButton(
            icon = Icons.AutoMirrored.Outlined.Send,
            description = stringResource(TLMR.strings.watch_party_send),
            size = size,
            onClick = onClick,
            isEnabled = isEnabled,
        )
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    description: String,
    size: Dp,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(ICON_SIZE)) }
}

private const val MAX_LINES = 4
private val HEIGHT = 48.dp
private val COMPACT_HEIGHT = 40.dp
private val ICON_SIZE = 22.dp
private val FIELD_SHAPE = RoundedCornerShape(24.dp)
