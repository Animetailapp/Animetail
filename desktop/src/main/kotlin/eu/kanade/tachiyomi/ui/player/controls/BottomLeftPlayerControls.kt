package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.player.controls.components.CurrentChapter
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.MergedChapter

/**
 * 1:1 desktop port of Android's `BottomLeftPlayerControls`.
 */
@Composable
fun BottomLeftPlayerControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    skipIntroSeconds: Int,
    currentChapter: MergedChapter?,
    onPrevious: () -> Unit,
    onRewind10: () -> Unit,
    onTogglePause: () -> Unit,
    onForward10: () -> Unit,
    onNext: () -> Unit,
    onSkipIntro: () -> Unit,
    onChapterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onPrevious, enabled = hasPrevious) {
            Icon(
                Icons.Default.SkipPrevious,
                contentDescription = stringRes("action_previous_episode", "Previous"),
                tint = Color.White,
            )
        }
        IconButton(onClick = onRewind10) {
            Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White)
        }
        FilledIconButton(onClick = onTogglePause) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringRes(if (isPlaying) "action_pause" else "action_play", "Play/Pause"),
            )
        }
        IconButton(onClick = onForward10) {
            Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White)
        }
        IconButton(onClick = onNext, enabled = hasNext) {
            Icon(
                Icons.Default.SkipNext,
                contentDescription = stringRes("action_next_episode", "Next"),
                tint = Color.White,
            )
        }
        OutlinedButton(onClick = onSkipIntro) {
            Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("+${skipIntroSeconds.takeIf { it > 0 } ?: 85}s")
        }
        if (currentChapter != null) {
            CurrentChapter(chapter = currentChapter, onClick = onChapterClick)
        }
    }
}
