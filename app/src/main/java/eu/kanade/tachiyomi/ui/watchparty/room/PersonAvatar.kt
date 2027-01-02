package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.sync.PersonState
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar

/**
 * Someone with what they are doing in a corner.
 *
 * @param surface the color it's on, which sets the corner apart.
 */
@Composable
internal fun PersonAvatar(
    name: String,
    state: PersonState,
    surface: Color,
    modifier: Modifier = Modifier,
    size: Dp = PERSON_AVATAR_SIZE,
) {
    Box(modifier) {
        ParticipantAvatar(
            name = name,
            size = size,
            modifier = Modifier.alpha(if (state == PersonState.Disconnected) DISCONNECTED_ALPHA else 1f),
        )
        val icon = state.icon() ?: return@Box
        val (container, content) = state.badgeColors()
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp)
                .size(22.dp)
                .border(2.dp, surface, CircleShape)
                .padding(2.dp)
                .clip(CircleShape)
                .background(container)
                .padding(3.dp),
        )
    }
}

private fun PersonState.icon(): ImageVector? = when (this) {
    PersonState.Playing, PersonState.InSync -> Icons.Filled.PlayArrow
    PersonState.Paused, PersonState.PausedAlone -> Icons.Filled.Pause
    PersonState.Loading -> Icons.Filled.HourglassBottom
    PersonState.Behind -> Icons.Filled.FastRewind
    PersonState.Ahead -> Icons.Filled.FastForward
    PersonState.WatchingOther -> Icons.Filled.Movie
    PersonState.Disconnected -> Icons.Filled.CloudOff
    PersonState.NotWatching -> null
}

@Composable
private fun PersonState.badgeColors(): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    return when {
        isTogether == false -> colors.tertiary to colors.onTertiary
        isTogether == true || this == PersonState.Playing -> colors.primary to colors.onPrimary
        else -> colors.outline to colors.surface
    }
}

/** The one of the text that tells the state. */
@Composable
internal fun PersonState.textColor(): Color {
    val colors = MaterialTheme.colorScheme
    return when {
        isTogether == false -> colors.tertiary
        isTogether == true || this == PersonState.Playing -> colors.primary
        else -> colors.onSurfaceVariant
    }
}

internal val PERSON_AVATAR_SIZE: Dp = 44.dp
private const val DISCONNECTED_ALPHA = .45f
