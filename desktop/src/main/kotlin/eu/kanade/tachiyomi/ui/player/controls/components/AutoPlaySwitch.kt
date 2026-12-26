package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

/**
 * 1:1 desktop port of Android's `AutoPlaySwitch`.
 */
@Composable
fun AutoPlaySwitch(
    isToggled: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = if (isToggled) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Gray.copy(alpha = 0.55f)
        },
        modifier = modifier
            .size(width = 48.dp, height = 24.dp)
            .clip(CircleShape)
            .clickable { onToggleAutoPlay(!isToggled) },
    ) {
        Box(
            contentAlignment = if (isToggled) Alignment.CenterEnd else Alignment.CenterStart,
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
        ) {
            Icon(
                imageVector = if (isToggled) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
                contentDescription = stringRes("enable_auto_play", "Auto-play"),
                tint = if (isToggled) MaterialTheme.colorScheme.onSecondaryContainer else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
