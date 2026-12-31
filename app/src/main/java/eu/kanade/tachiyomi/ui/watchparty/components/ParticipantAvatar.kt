package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.room.Participant

/** The initial of [name] over a color that is always the same for that name. */
@Composable
internal fun ParticipantAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val (container, content) = avatarColors(name)
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(container).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase().orEmpty(),
            color = content,
            fontWeight = FontWeight.SemiBold,
            fontSize = with(LocalDensity.current) { (size * INITIAL_RATIO).toSp() },
        )
    }
}

@Composable
private fun avatarColors(name: String): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    val palette = listOf(
        colors.primary to colors.onPrimary,
        colors.tertiary to colors.onTertiary,
        colors.secondary to colors.onSecondary,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        colors.primaryContainer to colors.onPrimaryContainer,
    )
    return palette[name.hashCode().mod(palette.size)]
}

/** The first few people of a room, each one over the previous. */
@Composable
internal fun AvatarStack(participants: List<Participant>, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Row(modifier) {
        participants.take(MAX_STACKED).forEachIndexed { index, participant ->
            ParticipantAvatar(
                name = participant.name,
                size = size,
                modifier = Modifier
                    .offset(x = -(size * OVERLAP) * index)
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            )
        }
    }
}

private const val INITIAL_RATIO = .42f
private const val OVERLAP = .3f
private const val MAX_STACKED = 3
